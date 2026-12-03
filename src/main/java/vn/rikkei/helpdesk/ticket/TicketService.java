package vn.rikkei.helpdesk.ticket;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.common.BadRequestException;
import vn.rikkei.helpdesk.common.BusinessException;
import vn.rikkei.helpdesk.common.PageResponse;
import vn.rikkei.helpdesk.common.ResourceNotFoundException;

@Service
@Transactional
public class TicketService {

    /** Các bước chuyển trạng thái được phép. */
    static final Map<String, List<String>> CHUYEN = Map.of(
            "OPEN", List.of("IN_PROGRESS"),
            "IN_PROGRESS", List.of("RESOLVED"),
            "RESOLVED", List.of("CLOSED", "IN_PROGRESS"),
            "CLOSED", List.of());

    private static final List<String> ACTIVE_STATUSES = List.of("OPEN", "IN_PROGRESS");
    private static final Map<String, Integer> SLA_HOURS = Map.of(
            "URGENT", 4, "HIGH", 24, "MEDIUM", 72, "LOW", 168);

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> search(String status, String priority, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new BadRequestException("page phải >= 0, size từ 1 đến 50");
        }
        PageRequest p = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(ticketRepository.search(status, priority, p).map(TicketResponse::from));
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        return TicketResponse.from(tim(id));
    }

    public TicketResponse create(CreateTicketRequest req) {
        Ticket t = new Ticket();
        t.setCustomerEmail(req.customerEmail().trim().toLowerCase());
        t.setSubject(req.subject().trim());
        t.setBody(req.body().trim());
        t.setPriority(req.priority() == null ? "MEDIUM" : req.priority());
        t.setStatus("OPEN");
        t.setCreatedAt(LocalDateTime.now().withNano(0));
        return TicketResponse.from(ticketRepository.save(t));
    }

    public TicketResponse changeStatus(Long id, String moi) {
        Ticket t = timDeCapNhat(id);
        if (!CHUYEN.get(t.getStatus()).contains(moi)) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Không chuyển được từ " + t.getStatus() + " sang " + moi);
        }
        t.setStatus(moi);
        if (moi.equals("RESOLVED")) {
            t.setResolvedAt(LocalDateTime.now().withNano(0));
        }
        if (moi.equals("IN_PROGRESS")) {
            t.setResolvedAt(null);
        }
        return TicketResponse.from(t);
    }

    public TicketResponse assign(Long id, String assignee) {
        Ticket t = timDeCapNhat(id);
        if (!ACTIVE_STATUSES.contains(t.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_STATE",
                    "Không thể phân công yêu cầu ở trạng thái " + t.getStatus());
        }
        t.setAssignee(assignee.toLowerCase(Locale.ROOT));
        t.setStatus("IN_PROGRESS");
        return TicketResponse.from(t);
    }

    @Transactional(readOnly = true)
    public List<SlaBreachResponse> slaBreaches() {
        LocalDateTime now = LocalDateTime.now();
        return ticketRepository.findByStatusIn(ACTIVE_STATUSES).stream()
                .map(t -> new SlaBreachResponse(t.getId(), t.getSubject(), t.getPriority(), t.getStatus(),
                        t.getCreatedAt(), Duration.between(t.getCreatedAt(), now).toHours(),
                        SLA_HOURS.get(t.getPriority())))
                .filter(breach -> breach.hoursOpen() > breach.slaHours())
                .sorted(Comparator.comparingLong((SlaBreachResponse b) -> b.hoursOpen() - b.slaHours())
                        .reversed()
                        .thenComparing(SlaBreachResponse::id))
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketStatsResponse stats() {
        Map<String, Long> byStatus = new HashMap<>();
        Map<String, Long> byPriority = new HashMap<>();
        CHUYEN.keySet().forEach(status -> byStatus.put(status, 0L));
        SLA_HOURS.keySet().forEach(priority -> byPriority.put(priority, 0L));

        long total = 0;
        for (TicketRepository.TicketCount count : ticketRepository.countByStatusAndPriority()) {
            long groupTotal = count.getTotal();
            total += groupTotal;
            byStatus.merge(count.getStatus(), groupTotal, Long::sum);
            byPriority.merge(count.getPriority(), groupTotal, Long::sum);
        }
        return new TicketStatsResponse(total, byStatus, byPriority);
    }

    Ticket tim(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> ticketNotFound(id));
    }

    private Ticket timDeCapNhat(Long id) {
        return ticketRepository.findForUpdate(id)
                .orElseThrow(() -> ticketNotFound(id));
    }

    private ResourceNotFoundException ticketNotFound(Long id) {
        return new ResourceNotFoundException("Không tìm thấy yêu cầu hỗ trợ id=" + id);
    }
}

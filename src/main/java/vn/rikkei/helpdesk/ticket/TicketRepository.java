package vn.rikkei.helpdesk.ticket;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Query("select t from Ticket t where (:status is null or t.status = :status) "
            + "and (:priority is null or t.priority = :priority)")
    Page<Ticket> search(@Param("status") String status, @Param("priority") String priority, Pageable pageable);

    List<Ticket> findByStatusIn(List<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> findForUpdate(@Param("id") Long id);

    @Query("select t.status as status, t.priority as priority, count(t) as total "
            + "from Ticket t group by t.status, t.priority")
    List<TicketCount> countByStatusAndPriority();

    interface TicketCount {
        String getStatus();
        String getPriority();
        long getTotal();
    }
}

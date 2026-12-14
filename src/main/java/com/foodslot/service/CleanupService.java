package com.foodslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.config.AppProperties;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.TimeSlot;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.TimeSlotRepository;

/**
 * Port of cron/cleanup_expired_slots.php.
 * 1. Cancel orders that are still 'pending' for slots that ended more than N hours ago.
 * 2. Soft-close slots whose end time has passed.
 * Orders in any other state (confirmed, preparing, ready, completed, cancelled) are never touched.
 */
@Service
public class CleanupService {

    private static final Logger log = LoggerFactory.getLogger(CleanupService.class);

    public record Result(int cancelledOrders, int disabledSlots) { }

    private final FoodOrderRepository orders;
    private final TimeSlotRepository slots;
    private final AppProperties props;
    private final Clock clock;

    public CleanupService(FoodOrderRepository orders, TimeSlotRepository slots, AppProperties props, Clock clock) {
        this.orders = orders;
        this.slots = slots;
        this.props = props;
        this.clock = clock;
    }

    @Transactional
    public Result cleanup() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime staleBefore = now.minusHours(props.getStaleOrderHours());

        // 1. stale pending orders
        int cancelled = 0;
        List<FoodOrder> pending = orders.findByStatusWithSlotOnOrBefore(OrderStatus.PENDING, now.toLocalDate());
        for (FoodOrder o : pending) {
            if (o.getSlot().getEndDateTime().isBefore(staleBefore)) {
                o.setStatus(OrderStatus.CANCELLED);
                cancelled++;
            }
        }

        // 2. expired slots
        int disabled = 0;
        for (TimeSlot s : slots.findByAvailableTrueAndSlotDateLessThanEqual(now.toLocalDate())) {
            if (s.getEndDateTime().isBefore(now)) {
                s.setAvailable(false);
                disabled++;
            }
        }

        log.info("Cleanup finished: cancelled {} stale pending order(s), disabled {} expired slot(s)", cancelled, disabled);
        return new Result(cancelled, disabled);
    }
}

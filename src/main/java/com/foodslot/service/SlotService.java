package com.foodslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.SlotJson;
import com.foodslot.dto.SlotView;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.TimeSlot;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.TimeSlotRepository;
import com.foodslot.util.Fmt;

/** Read side of the time-slot logic: which slots can a customer still book, and how full are they. */
@Service
@Transactional(readOnly = true)
public class SlotService {

    private final TimeSlotRepository slots;
    private final FoodOrderRepository orders;
    private final Clock clock;
    private final Fmt fmt;

    public SlotService(TimeSlotRepository slots, FoodOrderRepository orders, Clock clock, Fmt fmt) {
        this.slots = slots;
        this.orders = orders;
        this.clock = clock;
        this.fmt = fmt;
    }

    /**
     * Slots a customer can book right now: open, today or later, not yet started, and with free capacity.
     * Used by the menu page and by the real-time /user/check-slot endpoint.
     */
    public List<SlotView> bookableSlots(Integer restaurantId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();

        List<TimeSlot> candidates = slots
                .findByRestaurantIdAndSlotDateGreaterThanEqualAndAvailableTrueOrderBySlotDateAscStartTimeAsc(restaurantId, today);
        Map<Integer, Long> booked = bookedCounts(candidates);

        List<SlotView> result = new ArrayList<>();
        for (TimeSlot s : candidates) {
            if (!now.isBefore(s.getStartDateTime())) continue;          // already started
            SlotView v = toView(s, booked);
            if (v.getRemaining() > 0) result.add(v);                    // HAVING remaining > 0
        }
        return result;
    }

    /** Restaurant admin view: all upcoming slots (open or closed) with booking counts. */
    public List<SlotView> upcomingSlots(Integer restaurantId) {
        LocalDate today = LocalDate.now(clock);
        List<TimeSlot> list = slots
                .findByRestaurantIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(restaurantId, today);
        Map<Integer, Long> booked = bookedCounts(list);
        return list.stream().map(s -> toView(s, booked)).collect(Collectors.toList());
    }

    /** Number of open slots from today on (shown on the restaurant cards). */
    public long countOpenSlots(Integer restaurantId) {
        return slots.countByRestaurantIdAndSlotDateGreaterThanEqualAndAvailableTrue(restaurantId, LocalDate.now(clock));
    }

    /** JSON shape of check_slot.php */
    public List<SlotJson> bookableSlotsJson(Integer restaurantId) {
        return bookableSlots(restaurantId).stream().map(v -> {
            SlotJson j = new SlotJson();
            j.setSlotId(v.getSlotId());
            j.setDate(v.getDate().toString());
            j.setDateLabel(fmt.dayShort(v.getDate()));
            j.setStart(fmt.time(v.getStart()));
            j.setEnd(fmt.time(v.getEnd()));
            j.setRemaining(v.getRemaining());
            j.setFull(false);
            return j;
        }).collect(Collectors.toList());
    }

    private Map<Integer, Long> bookedCounts(Collection<TimeSlot> list) {
        if (list.isEmpty()) return new HashMap<>();
        List<Integer> ids = list.stream().map(TimeSlot::getId).collect(Collectors.toList());
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : orders.countActiveBySlots(ids, OrderStatus.CANCELLED)) {
            map.put((Integer) row[0], (Long) row[1]);
        }
        return map;
    }

    private SlotView toView(TimeSlot s, Map<Integer, Long> booked) {
        int max = s.getMaxOrders() == null ? 0 : s.getMaxOrders();
        int taken = booked.getOrDefault(s.getId(), 0L).intValue();
        return new SlotView(s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(), max, taken, s.isAvailable());
    }
}

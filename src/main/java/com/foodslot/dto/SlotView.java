package com.foodslot.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** A time slot together with its current booking count. */
public class SlotView {

    private Integer slotId;
    private LocalDate date;
    private LocalTime start;
    private LocalTime end;
    private int maxOrders;
    private int booked;
    private boolean available;

    public SlotView(Integer slotId, LocalDate date, LocalTime start, LocalTime end,
                    int maxOrders, int booked, boolean available) {
        this.slotId = slotId;
        this.date = date;
        this.start = start;
        this.end = end;
        this.maxOrders = maxOrders;
        this.booked = booked;
        this.available = available;
    }

    public int getRemaining() { return Math.max(0, maxOrders - booked); }

    public boolean isFull() { return booked >= maxOrders; }

    /** Fill percentage 0-100 for the capacity bar. */
    public int getPercent() { return maxOrders <= 0 ? 0 : Math.min(100, (int) Math.round(booked * 100.0 / maxOrders)); }

        public Integer getSlotId() { return slotId; }
    public void setSlotId(Integer slotId) { this.slotId = slotId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getStart() { return start; }
    public void setStart(LocalTime start) { this.start = start; }
    public LocalTime getEnd() { return end; }
    public void setEnd(LocalTime end) { this.end = end; }
    public int getMaxOrders() { return maxOrders; }
    public void setMaxOrders(int maxOrders) { this.maxOrders = maxOrders; }
    public int getBooked() { return booked; }
    public void setBooked(int booked) { this.booked = booked; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}

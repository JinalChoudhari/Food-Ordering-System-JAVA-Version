package com.foodslot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** One entry of the GET /user/check-slot response (same keys as check_slot.php). */
public class SlotJson {

    @JsonProperty("slot_id")
    private Integer slotId;
    private String date;
    @JsonProperty("date_label")
    private String dateLabel;
    private String start;
    private String end;
    private int remaining;
    @JsonProperty("is_full")
    private boolean full;

        public Integer getSlotId() { return slotId; }
    public void setSlotId(Integer slotId) { this.slotId = slotId; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getDateLabel() { return dateLabel; }
    public void setDateLabel(String dateLabel) { this.dateLabel = dateLabel; }
    public String getStart() { return start; }
    public void setStart(String start) { this.start = start; }
    public String getEnd() { return end; }
    public void setEnd(String end) { this.end = end; }
    public int getRemaining() { return remaining; }
    public void setRemaining(int remaining) { this.remaining = remaining; }
    public boolean isFull() { return full; }
    public void setFull(boolean full) { this.full = full; }
}

package com.booking;

import jakarta.persistence.*;

// The unique constraint stops two people booking the same seat
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"tripId", "seatNo"}))
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long tripId;
    public int seatNo;
    public String passenger;
}

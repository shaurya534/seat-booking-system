package com.booking;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/bookings")
public class BookingController {
    private static final int SEATS = 40;
    private final BookingRepository repo;

    public BookingController(BookingRepository repo) { this.repo = repo; }

    // What the page sees: other passengers' names and ids stay hidden
    public record Seat(Long id, int seatNo, String passenger) {}

    private boolean isAdmin(Authentication user) {
        return user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean canCancel(Booking b, Authentication user) {
        return isAdmin(user) || user.getName().equals(b.passenger);
    }

    @GetMapping("/me")
    public String me(Authentication user) {
        return user.getName();
    }

    @GetMapping
    public List<Seat> list(@RequestParam("tripId") Long tripId, Authentication user) {
        return repo.findByTripId(tripId).stream()
                .map(b -> canCancel(b, user)
                        ? new Seat(b.id, b.seatNo, b.passenger)
                        : new Seat(null, b.seatNo, null))
                .toList();
    }

    @PostMapping
    public Booking book(@RequestBody Booking b, Authentication user) {
        if (b.tripId == null || b.seatNo < 1 || b.seatNo > SEATS)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking");
        b.id = null;                  // never overwrite an existing booking
        b.passenger = user.getName(); // taken from the login, not from the request
        try {
            return repo.saveAndFlush(b);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat already booked");
        }
    }

    @DeleteMapping("/{id}")
    public void cancel(@PathVariable("id") Long id, Authentication user) {
        Booking b = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!canCancel(b, user))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your booking");
        repo.delete(b);
    }
}

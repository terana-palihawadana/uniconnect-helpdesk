package com.uniconnect.helpdesk.service;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.SessionBookingRepository;
import com.uniconnect.helpdesk.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SessionBookingService {

    private final SessionBookingRepository bookingRepository;
    private final UserRepository userRepository;

    public SessionBookingService(SessionBookingRepository bookingRepository, UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SessionBooking createBooking(Long academicId, String note, User student) {
        User academic = userRepository.findById(academicId)
                .orElseThrow(() -> new IllegalArgumentException("Academic user not found"));

        if (!academic.getRole().equals("ACADEMIC")) {
            throw new IllegalArgumentException("Selected user is not an academic staff");
        }

        SessionBooking booking = new SessionBooking();
        booking.setStudent(student);
        booking.setAcademic(academic);
        booking.setNote(FormText.required("Note", note, 1000));
        return bookingRepository.save(booking);
    }

    @Transactional
    public SessionBooking updateNote(Long bookingId, String newNote, User user) {
        SessionBooking booking = getBookingById(bookingId);
        if (!booking.canEditOrDelete(user)) {
            throw new IllegalStateException("Cannot update note");
        }
        booking.setNote(FormText.required("Note", newNote, 1000));
        return bookingRepository.save(booking);
    }

    @Transactional
    public void deleteBooking(Long bookingId, User user) {
        SessionBooking booking = getBookingById(bookingId);
        if (!booking.canEditOrDelete(user)) {
            throw new IllegalStateException("Cannot delete booking");
        }
        bookingRepository.delete(booking);
    }

    @Transactional
    public SessionBooking acceptBooking(Long bookingId, LocalDateTime startTime, User academic) {
        SessionBooking booking = getBookingById(bookingId);
        if (!booking.canAcceptOrReject(academic)) {
            throw new IllegalStateException("Cannot accept booking");
        }
        booking.setStatus(SessionBooking.BookingStatus.ACCEPTED);
        booking.setAssignedStartTime(startTime);
        return bookingRepository.save(booking);
    }

    @Transactional
    public SessionBooking rejectBooking(Long bookingId, User academic) {
        SessionBooking booking = getBookingById(bookingId);
        if (!booking.canAcceptOrReject(academic)) {
            throw new IllegalStateException("Cannot reject booking");
        }
        booking.setStatus(SessionBooking.BookingStatus.REJECTED);
        return bookingRepository.save(booking);
    }

    public List<SessionBooking> getStudentBookings(User student) {
        return bookingRepository.findByStudentOrderByRequestedAtDesc(student);
    }

    public List<SessionBooking> getAcademicPendingBookings(User academic) {
        return bookingRepository.findByAcademicAndStatusOrderByRequestedAtAsc(academic, SessionBooking.BookingStatus.PENDING);
    }

    public List<SessionBooking> getAcademicBookings(User academic) {
        return bookingRepository.findByAcademicOrderByRequestedAtDesc(academic);
    }

    public SessionBooking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
    }
}
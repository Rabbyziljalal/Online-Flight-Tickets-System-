package com.flightsystem.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import com.flightsystem.model.Booking;
import com.flightsystem.model.BookingFlight;
import com.flightsystem.model.Flight;
import com.flightsystem.model.Passenger;
import com.flightsystem.model.SeatReservation;

@Service
public class BoardingPassService {

    public byte[] generateBoardingPass(Booking booking) throws Exception {
        Flight flight = null;
        if (booking.getBookingFlights() != null && !booking.getBookingFlights().isEmpty()) {
            BookingFlight bf = booking.getBookingFlights().get(0);
            flight = bf.getFlight();
        }

        Passenger passenger = booking.getPassenger();
        String seatNumber = "N/A";
        if (booking.getSeatReservations() != null && !booking.getSeatReservations().isEmpty()) {
            SeatReservation sr = booking.getSeatReservations().get(0);
            if (sr.getSeat() != null) {
                seatNumber = sr.getSeat().getSeatNumber();
            }
        }

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A6);
            document.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                float w = page.getMediaBox().getWidth();
                float h = page.getMediaBox().getHeight();

                // Header bar
                cs.setNonStrokingColor(new Color(27, 43, 94));
                cs.addRect(0, h - 40, w, 40);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 14);
                cs.newLineAtOffset(20, h - 28);
                cs.showText("FlyNova");
                cs.endText();

                cs.setNonStrokingColor(new Color(232, 160, 32));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 10);
                cs.newLineAtOffset(65, h - 28);
                cs.showText("BOARDING PASS");
                cs.endText();

                float y = h - 60;
                float leftX = 20;
                float rightX = w / 2 + 5;
                float lineHeight = 14;

                cs.setNonStrokingColor(Color.BLACK);

                // Passenger
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                cs.showText("PASSENGER");
                cs.endText();
                y -= 12;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 9);
                cs.newLineAtOffset(leftX, y);
                cs.showText(passenger != null ? passenger.getFullName() : "N/A");
                cs.endText();

                // Reference
                y -= lineHeight + 4;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                cs.showText("BOOKING REFERENCE");
                cs.endText();
                y -= 12;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 10);
                cs.newLineAtOffset(leftX, y);
                cs.showText(booking.getBookingReference());
                cs.endText();

                // Flight
                y -= lineHeight + 4;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                cs.showText("FLIGHT");
                cs.endText();
                y -= 12;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 10);
                cs.newLineAtOffset(leftX, y);
                cs.showText(flight != null ? flight.getFlightNumber() : "N/A");
                cs.endText();

                // Date
                y -= lineHeight + 4;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                cs.showText("DATE");
                cs.endText();
                y -= 12;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 9);
                cs.newLineAtOffset(leftX, y);
                if (flight != null && flight.getDepartureTime() != null) {
                    cs.showText(flight.getDepartureTime().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                // Right column: Gate & Seat
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(rightX, h - 60);
                cs.showText("GATE");
                cs.endText();
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 12);
                cs.newLineAtOffset(rightX, h - 60 - 12);
                cs.showText(booking.getBoardingGate());
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(rightX, h - 60 - lineHeight - 4);
                cs.showText("SEAT");
                cs.endText();
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 14);
                cs.setNonStrokingColor(new Color(27, 43, 94));
                cs.newLineAtOffset(rightX, h - 60 - lineHeight - 4 - 12);
                cs.showText(seatNumber);
                cs.endText();
                cs.setNonStrokingColor(Color.BLACK);

                // Route
                y = h / 2 - 10;
                cs.setNonStrokingColor(new Color(27, 43, 94));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 18);
                cs.newLineAtOffset(leftX, y);
                if (flight != null && flight.getDepartureAirport() != null) {
                    cs.showText(flight.getDepartureAirport().getCode());
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                cs.setNonStrokingColor(new Color(200, 200, 200));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16);
                cs.newLineAtOffset(w / 2 - 20, y);
                cs.showText("->");
                cs.endText();

                cs.setNonStrokingColor(new Color(27, 43, 94));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 18);
                cs.newLineAtOffset(w / 2 + 5, y);
                if (flight != null && flight.getArrivalAirport() != null) {
                    cs.showText(flight.getArrivalAirport().getCode());
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                // City names
                y -= 14;
                cs.setNonStrokingColor(new Color(100, 100, 100));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                if (flight != null && flight.getDepartureAirport() != null) {
                    cs.showText(flight.getDepartureAirport().getCity());
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(w / 2 + 5, y);
                if (flight != null && flight.getArrivalAirport() != null) {
                    cs.showText(flight.getArrivalAirport().getCity());
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                // Departure/Arrival times
                y -= 20;
                cs.setNonStrokingColor(Color.BLACK);
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(leftX, y);
                cs.showText("DEPARTURE");
                cs.endText();
                y -= 12;
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 10);
                cs.newLineAtOffset(leftX, y);
                if (flight != null && flight.getDepartureTime() != null) {
                    cs.showText(flight.getDepartureTime().format(DateTimeFormatter.ofPattern("HH:mm")));
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA, 7);
                cs.newLineAtOffset(w / 2 + 5, y + 12);
                cs.showText("ARRIVAL");
                cs.endText();
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 10);
                cs.newLineAtOffset(w / 2 + 5, y);
                if (flight != null && flight.getArrivalTime() != null) {
                    cs.showText(flight.getArrivalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
                } else {
                    cs.showText("N/A");
                }
                cs.endText();

                // Status
                y = 20;
                cs.setNonStrokingColor(new Color(0, 150, 0));
                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 8);
                cs.newLineAtOffset(leftX, y);
                cs.showText("CHECKED IN");
                cs.endText();

                // Airline
                if (flight != null && flight.getAirline() != null) {
                    cs.setNonStrokingColor(new Color(100, 100, 100));
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 7);
                    cs.newLineAtOffset(rightX, y);
                    cs.showText(flight.getAirline().getName());
                    cs.endText();
                }

                // Divider
                cs.setStrokingColor(new Color(220, 220, 220));
                cs.setLineWidth(0.5f);
                float dividerY = h / 2 + 30;
                cs.moveTo(leftX, dividerY);
                cs.lineTo(w - leftX, dividerY);
                cs.stroke();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.save(baos);
            return baos.toByteArray();
        }
    }
}
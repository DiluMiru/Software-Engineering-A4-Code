package test;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import flight.FlightSearch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

class FlightSearchTest {
	
	private FlightSearch fs;
    private Clock fixedClock;
    
    @BeforeEach
    void setup() {
        // Fix "today" to 01/10/2025 in system default zone
        LocalDate fixedDate = LocalDate.of(2025, 10, 1);
        fixedClock = Clock.fixed(fixedDate.atStartOfDay(ZoneId.systemDefault()).toInstant(),ZoneId.systemDefault());
        fs = new FlightSearch(fixedClock);
    }

	@Test
	@DisplayName("C1: total passengers < 1 is invalid and must not mutate state")
	void c1_totalBelowLowerBound_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Seed valid state first
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"02/10/2025","pvg","economy",1,0,0));

	    // Try invalid total = 0
	    boolean ok = fs.runFlightSearch("05/10/2025","syd",false,"06/10/2025","lax","economy",0,0,0);

	    assertFalse(ok, "total=0 should be invalid");

	    // State must remain as the previously-seeded valid state
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("02/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(1,            fs.getAdultPassengerCount());
	    assertEquals(0,            fs.getChildPassengerCount());
	    assertEquals(0,            fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C1: total passengers > 9 is invalid")
	void c1_totalAboveUpperBound() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // total = 10 (invalid)
	    assertFalse(fs.runFlightSearch("10/10/2025","mel",false,"12/10/2025","pvg","economy",5,4,1));
	}

	@Test
	@DisplayName("C1: boundary valid totals 1 and 9")
	void c1_boundaryValidTotals() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // total = 1 (valid)
	    assertTrue(fs.runFlightSearch("10/10/2025","mel",false,"10/10/2025","pvg","economy",1,0,0));

	    // total = 9 (valid). Use a distribution that will still pass other rules:
	    // e.g., adults=3, children=6, infants=0 (children <= 2 per adult)
	    assertTrue(fs.runFlightSearch("15/10/2025","syd",false,"16/10/2025","lax","economy",3,6,0));
	}

	@Test
	@DisplayName("C2: Child + emergency row - invalid; no state mutation")
	void c2_childWithEmergencyRow_invalid_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Seed with a valid state first
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"02/10/2025","pvg","economy",1,0,0));

	    // Now attempt invalid: child present + emergency row = true
	    boolean ok = fs.runFlightSearch("05/10/2025","syd",true,"06/10/2025","lax","economy",1,1,0);

	    assertFalse(ok);

	    // State should remain from the valid call above
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("02/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(1, fs.getAdultPassengerCount());
	    assertEquals(0, fs.getChildPassengerCount());
	    assertEquals(0, fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C2: Child in first class - invalid")
	void c2_childInFirst_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("05/10/2025","mel",false,"06/10/2025","pvg","first",1,1,0));
	}

	@Test
	@DisplayName("C2: No children - rule does not restrict")
	void c2_noChildren_okEvenIfFirstOrEmergencyFalse() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // First class is fine when there are no children (other rules must still pass)
	    assertTrue(fs.runFlightSearch("10/10/2025","syd",false,"12/10/2025","lax","first",1,0,0));

	    // Emergency row is controlled by Condition 10 (only economy can request it);
	    // but with no children present, Condition 2 does not block it.
	    assertTrue(fs.runFlightSearch("15/10/2025","mel",true,"16/10/2025","pvg","economy",1,0,0));
	}

	@Test
	@DisplayName("C3: Infant + emergency row - invalid; state must not change")
	void c3_infantWithEmergencyRow_invalid_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Seed a valid state first (no infants, no children)
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"02/10/2025","pvg","economy", 1,0,0));

	    // Now attempt invalid: infant present + emergency row = true
	    boolean ok = fs.runFlightSearch("05/10/2025","syd",true,"06/10/2025","lax","economy",1,0,1);

	    assertFalse(ok, "Infants cannot be placed in emergency rows");

	    // Verify previous valid state remains unchanged
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("02/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(1, fs.getAdultPassengerCount());
	    assertEquals(0, fs.getChildPassengerCount());
	    assertEquals(0, fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C3: Infant in business class - invalid")
	void c3_infantInBusiness_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // 1 infant, class = business (other conditions valid)
	    assertFalse(fs.runFlightSearch("10/10/2025","mel",false,"12/10/2025","pvg","business",1,0,1),"Infants are not allowed in business class");
	}

	@Test
	@DisplayName("C3: Infant allowed in economy/first when non-emergency and other rules satisfied")
	void c3_control_validInfantNotBusinessNotEmergency() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Infant in economy, not emergency → valid (C5 respected: infants ≤ adults)
	    assertTrue(fs.runFlightSearch("15/10/2025","syd",false,"16/10/2025","lax","economy",1,0,1));

	    // Infant in first, not emergency → valid (C5 respected)
	    assertTrue(fs.runFlightSearch("20/10/2025","cdg",false,"22/10/2025","doh","first",2,0,1));
	}	

	@Test
	@DisplayName("C4: More than 2 children per adult - invalid; no state mutation")
	void c4_childrenExceedTwoPerAdult_invalid_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Seed valid state
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"02/10/2025","pvg","economy",2,2,0));

	    // Now violate C4: 3 children with 1 adult (>2 per adult)
	    boolean ok = fs.runFlightSearch("10/10/2025","syd",false,"12/10/2025","lax","economy",1,3,0);

	    assertFalse(ok);

	    // Verify previous valid state remains
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("02/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(2, fs.getAdultPassengerCount());
	    assertEquals(2, fs.getChildPassengerCount());
	    assertEquals(0, fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C4: Children present but zero adults - invalid")
	void c4_childrenWithZeroAdults_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","syd",false,"12/10/2025","lax","economy",0,1,0));
	}

	@Test
	@DisplayName("C4 boundary valid: exactly 2 children per adult")
	void c4_boundaryValid_exactTwoPerAdult() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertTrue(fs.runFlightSearch("15/10/2025","mel",false,"16/10/2025","pvg","economy",2,4,0)); // exactly 2 per adult
	}

	@Test
	@DisplayName("C5: Infants exceed adults - invalid; no state mutation")
	void c5_infantsExceedAdults_invalid_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // Seed valid state
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"01/10/2025","pvg","economy",1,0,0));

	    // 2 infants but 1 adult → invalid
	    boolean ok = fs.runFlightSearch("20/10/2025","syd",false,"22/10/2025","lax","economy",1,0,2);

	    assertFalse(ok);

	    // Verify previous valid state remains
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("01/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(1, fs.getAdultPassengerCount());
	    assertEquals(0, fs.getChildPassengerCount());
	    assertEquals(0, fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C5: Infant with zero adults-  invalid explicitly")
	void c5_infantWithZeroAdults_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("25/10/2025","mel",false,"26/10/2025","pvg","economy",0,0,1));
	}

	@Test
	@DisplayName("C5 boundary valid: infants equal adults")
	void c5_boundaryValid_infantsEqualAdults() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // 2 adults, 0 children, 2 infants (exactly 1 per adult)
	    assertTrue(fs.runFlightSearch("28/10/2025","cdg",false,"30/10/2025","doh","first",2,0,2));
	}
	
	@Test
	@DisplayName("C6: Departure yesterday - invalid; state must not change")
	void c6_departureInPast_invalid_noStateChange() {
	    FlightSearch fs = new FlightSearch(fixedClock); // fixed to 01/10/2025 in @BeforeEach

	    // Seed a valid state first
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"02/10/2025","pvg","economy",1,0,0));

	    // Attempt an invalid call: dep is 30/09/2025 (yesterday)
	    boolean ok = fs.runFlightSearch("30/09/2025","syd",false,"02/10/2025","lax","economy",1,0,0);

	    assertFalse(ok);

	    // Verify previous valid state remains
	    assertEquals("01/10/2025", fs.getDepartureDate());
	    assertEquals("mel",        fs.getDepartureAirportCode());
	    assertEquals("02/10/2025", fs.getReturnDate());
	    assertEquals("pvg",        fs.getDestinationAirportCode());
	    assertEquals("economy",    fs.getSeatingClass());
	    assertEquals(1, fs.getAdultPassengerCount());
	    assertEquals(0, fs.getChildPassengerCount());
	    assertEquals(0, fs.getInfantPassengerCount());
	}

	@Test
	@DisplayName("C6: Departure today and future - valid")
	void c6_departureTodayOrFuture_valid() {
	    FlightSearch fs = new FlightSearch(fixedClock); 

	    // dep == today 
	    assertTrue(fs.runFlightSearch("01/10/2025","mel",false,"01/10/2025","pvg","economy",1,0,0));

	    // dep > today (allowed)
	    assertTrue(fs.runFlightSearch("05/10/2025","mel",false,"06/10/2025","pvg","economy",1,0,0));
	}

	@Test
	@DisplayName("C7: Wrong format (MM/dd/yyyy) - invalid")
	void c7_wrongFormat_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("12/31/2025","mel",false,"01/01/2026","pvg","economy",1,0,0),"Must use dd/MM/yyyy and strict calendar parsing");
	}

	@Test
	@DisplayName("C7: Impossible date (29/02/2026 non-leap) - invalid")
	void c7_impossibleDate_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("29/02/2026","mel",false,"05/03/2026","pvg","economy",1,0,0),"2026 is not a leap year");
	}

	@Test
	@DisplayName("C7: Valid strict dates including leap year e.g., 29/02/2028 - valid")
	void c7_control_validStrictDates() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertTrue(fs.runFlightSearch("29/02/2028","syd",false,"01/03/2028","lax","economy",1,0,0));
	}

	@Test
	@DisplayName("C8: Return before departure - invalid")
	void c8_returnBeforeDeparture_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","mel",false,"09/10/2025","pvg","economy",1,0,0));
	}

	@Test
	@DisplayName("C8: Same-day return allowed - valid")
	void c8_sameDayReturn_valid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertTrue(fs.runFlightSearch("15/11/2025","syd",false,"15/11/2025","lax","premium economy",2,2,0));
	}

	@Test
	@DisplayName("C9: Unsupported class - invalid")
	void c9_unsupportedClass_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","mel",false,"12/10/2025","pvg","ultra economy",1,0,0));
	}

	@Test
	@DisplayName("C9: Allowed class spot-checks - valid when other rules pass")
	void c9_allowedClasses_valid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // premium economy
	    assertTrue(fs.runFlightSearch("10/10/2025","mel",false,"12/10/2025","pvg","premium economy",1,0,0));

	    // business (no infants)
	    assertTrue(fs.runFlightSearch("20/10/2025","syd",false,"22/10/2025","lax","business",2,0,0));

	    // first (no children)
	    assertTrue(fs.runFlightSearch("25/10/2025","cdg",false,"27/10/2025","doh","first",1,0,0));
	}
	
	@Test
	@DisplayName("C10: Emergency row requested in non-economy → invalid")
	void c10_emergencyRowInNonEconomy_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","mel",true,"12/10/2025","pvg","premium economy",1,0,0));
	}

	@Test
	@DisplayName("C10: Emergency row in economy with no children/infants → valid")
	void c10_emergencyRowInEconomy_validWhenNoChildInfant() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    // No children or infants so Condition 2/3 don't block; economy so C10 allows emergency row
	    assertTrue(fs.runFlightSearch("15/10/2025","syd",true,"16/10/2025","lax","economy",1,0,0));
	}

	
	@Test
	@DisplayName("C11: Departure airport not allowed - invalid")
	void c11_departureNotAllowed_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","bne",false,"12/10/2025","pvg","economy",1,0,0),"Only syd, mel, lax, cdg, del, pvg, doh are allowed");
	}

	@Test
	@DisplayName("C11: Departure equals destination - invalid")
	void c11_depEqualsDst_invalid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertFalse(fs.runFlightSearch("10/10/2025","mel",false,"12/10/2025","mel","economy",1,0,0));
	}

	@Test
	@DisplayName("C11 control: Allowed codes and different airports - valid")
	void c11_control_allowedCodes_valid() {
	    FlightSearch fs = new FlightSearch(fixedClock);

	    assertTrue(fs.runFlightSearch("20/10/2025","del",false,"25/10/2025","pvg","economy",1,0,0));
	}


}

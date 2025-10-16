package flight;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Set;

public class FlightSearch {
   private String  departureDate;
   private String  departureAirportCode;
   private boolean emergencyRowSeating;
   private String  returnDate;
   private String  destinationAirportCode; 
   private String  seatingClass;
   private int     adultPassengerCount;
   private int     childPassengerCount;
   private int     infantPassengerCount;

   private final Clock clock;
   
   public FlightSearch() {
       this(Clock.systemDefaultZone());
   }

   public FlightSearch(Clock clock) {
       this.clock = Objects.requireNonNull(clock);
   }
   
   private static final Set<String> ALLOWED_CLASSES = Set.of("economy", "premium economy", "business", "first");
   private static final Set<String> ALLOWED_AIRPORTS = Set.of("syd","mel","lax","cdg","del","pvg","doh");
   
   private static final DateTimeFormatter STRICT_DDMMYYYY = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
   
   public boolean runFlightSearch(String departureDate,    String departureAirportCode,   boolean emergencyRowSeating, 
                                  String returnDate,       String destinationAirportCode, String seatingClass, 
                                  int adultPassengerCount, int childPassengerCount,       int infantPassengerCount) {
      boolean valid = true;

      
      
      //condition 1
      int total = adultPassengerCount + childPassengerCount + infantPassengerCount;
      if (total < 1 || total > 9) {
    	  return false;
      }
      
      //condition 2
      if (childPassengerCount > 0) {
    	    if (emergencyRowSeating) return false;
    	    if ("first".equals(seatingClass)) return false;
      }
      
      //condition 3
      if (infantPassengerCount > 0) {
          if (emergencyRowSeating) return false;
          if ("business".equals(seatingClass)) return false;
      }
      
      //condition 4
      if (childPassengerCount > 0) {
          if (adultPassengerCount <= 0) return false;             // needs at least one adult
          if (childPassengerCount > 2 * adultPassengerCount) return false; // max 2 per adult
      }

      //condition 5
      if (infantPassengerCount > adultPassengerCount) {
          return false; // also implicitly covers "infants with 0 adults"
      }
      
      //condition 7
      LocalDate dep;
      LocalDate ret;
      try {
          dep = LocalDate.parse(departureDate, STRICT_DDMMYYYY);
          ret = LocalDate.parse(returnDate, STRICT_DDMMYYYY);
      } catch (Exception e) {
          return false; // invalid format or impossible date (e.g., 31/11/2025 or 29/02/2026)
      }

      //condition 6
      LocalDate today = LocalDate.now(clock);
      if (dep.isBefore(today)) {
          return false;
      }
      
      //condition 8
      if (ret.isBefore(dep)) {
          return false;
      }

      //condition 9
      if (!ALLOWED_CLASSES.contains(seatingClass)) {
          return false;
      }
      
      //condition 10
      if (emergencyRowSeating && !"economy".equals(seatingClass)) {
          return false;
      }

      //condition 11
      if (!ALLOWED_AIRPORTS.contains(departureAirportCode) || !ALLOWED_AIRPORTS.contains(destinationAirportCode) || departureAirportCode.equals(destinationAirportCode)) {
              return false;
      }
      
      this.departureDate = departureDate;
      this.departureAirportCode = departureAirportCode;
      this.emergencyRowSeating = emergencyRowSeating;
      this.returnDate = returnDate;
      this.destinationAirportCode = destinationAirportCode;
      this.seatingClass = seatingClass;
      this.adultPassengerCount = adultPassengerCount;
      this.childPassengerCount = childPassengerCount;
      this.infantPassengerCount = infantPassengerCount;
      
      return valid;
   }
   

	public String getDepartureDate() { return departureDate; }
	public String getDepartureAirportCode() { return departureAirportCode; }
	public boolean isEmergencyRowSeating() { return emergencyRowSeating; }
	public String getReturnDate() { return returnDate; }
	public String getDestinationAirportCode() { return destinationAirportCode; }
	public String getSeatingClass() { return seatingClass; }
	public int getAdultPassengerCount() { return adultPassengerCount; }
	public int getChildPassengerCount() { return childPassengerCount; }
	public int getInfantPassengerCount() { return infantPassengerCount; }
}


package pl.inero.seatech.generator.boundary.service;

import org.springframework.stereotype.Service;

@Service
public class NameGeneratorService {
    private final String[] companyNameFirstWord = {
            "Ocean", "Sea", "Maritime", "Global", "International", "Pacific", "Atlantic", "Mediterranean", "Caribbean",
            "Indian", "Arctic", "Antarctic", "Baltic", "Red", "Black", "Yellow", "White", "Green", "Blue", "Silver",
            "Golden", "Royal", "Northern", "Southern", "Eastern", "Western", "Universal", "Continental", "Metro",
            "Coastal", "Harbor", "Port", "Trade", "Cargo", "Liberty", "Titan", "Neptune", "Poseidon", "Aurora", "Stellar",
            "Lunar", "Solar", "Nova", "Galaxy", "Eclipse", "Infinity", "Endeavor", "Constellation", "Victory", "Union",
            "Harmony", "Enterprise", "Vanguard", "Phoenix", "Mercury", "Pioneer", "Explorer"
    };

    private final String[] companyNameLastWord = {
            "Shipping", "Logistics", "Transport", "Freight", "Cargo", "Maritime", "Navigation", "Trade", "Carrier",
            "Forwarder", "Broker", "Agency", "Services", "Lines", "Express", "Delivery", "Supply", "Distribution",
            "Transit", "Solutions", "Network", "Group", "Fleet", "Voyage", "Navigation", "Operations", "Management",
            "Agency", "Charter", "Line", "Express", "Delivery", "Supply", "Distribution", "Transit", "Solutions",
            "Network", "Group", "Fleet", "Voyage", "Navigation", "Operations", "Management", "Agency", "Charter"
    };

    private final String[] companySuffixes = {
            "Ltd.", "Inc.", "Corp.", "LLC", "GmbH", "S.A.", "Company", "International", "Shipping", "Logistics",
            "Group"
    };

    private final String[] nationalityCodes = {
            "PL", "DE", "FR", "GB", "US", "RU", "CN", "JP", "KR", "BR", "AU", "CA", "IN", "IT", "ES", "NL", "BE", "SE",
            "NO", "DK", "FI", "CZ", "SK", "HU", "AT", "CH", "PT", "IE", "GR", "TR", "RO", "BG", "HR", "RS", "SI", "LT",
            "LV", "EE", "UA", "BY", "MD", "KZ", "UZ", "TM", "KG", "TJ", "AZ", "GE", "AM", "IL", "SA", "AE", "EG", "ZA",
            "NG", "KE", "ET", "SD", "MA", "DZ", "TN", "LY", "SY", "IQ", "IR", "AF", "PK", "IN", "NP", "BD", "LK", "TH",
            "VN", "MY", "ID", "PH", "SG", "MM", "KH", "LA", "TW", "KR", "KP", "MN", "RU", "KZ", "UZ", "TM", "KG", "TJ",
            "CN", "JP", "HK", "MO", "TW", "KP", "KR", "MN", "VN", "LA", "KH", "TH", "MY", "SG", "ID", "PH", "MM", "BN",
            "TL", "NP", "BD", "LK", "IN", "PK", "AF", "IR", "IQ", "SY", "LB", "IL", "JO", "SA", "YE", "OM", "AE", "QA",
            "KW", "BH", "CY", "TR", "GR", "MK", "AL", "RS", "ME", "BA", "HR", "SI", "HU", "SK", "CZ", "PL", "DE", "AT",
    };

    // professional commercial cargo ships
    private final String[] vesselFirstWord = {
            "Atlantic", "Pacific", "Global", "Ocean", "Blue", "Red", "Green", "Silver", "Golden", "Royal", "Northern",
            "Southern", "Eastern", "Western", "Universal", "Continental", "Metro", "Coastal", "Maritime", "Sky",
            "Wind", "Wave", "Sea", "Port", "Harbor", "Trade", "Cargo", "Liberty", "Titan", "Neptune", "Poseidon",
            "Aurora", "Stellar", "Lunar", "Solar", "Nova", "Galaxy", "Eclipse", "Infinity", "Endeavor", "Constellation",
            "Victory", "Union", "Harmony", "Enterprise", "Vanguard", "Phoenix", "Mercury", "Pioneer", "Explorer"
    };

    private final String[] vesselLastWord = {
            "Trader", "Carrier", "Freighter", "Transporter", "Voyager", "Navigator", "Merchant", "Tanker", "Hauler",
            "Shipper", "Rover", "Courier", "Liner", "Runner", "Pioneer", "Venturer", "Adventurer", "Exporter",
            "Navigator", "Pathfinder", "Distributor", "Sailer", "Marine", "Rider", "Transport", "Freightliner", "Conveyer",
            "Mariner", "Challenger", "Forwarder", "Seafarer", "Star", "Crusader", "Glider", "Horizon", "Discoverer",
            "Traderline", "Overseer", "Defender", "Champion", "Deliverer", "Endeavour", "Oceanliner", "Wavebreaker",
            "Pathmaker", "Trailblazer", "Fleetmaster", "Prospector"
    };

    private final String[] portNames1 = {
            "Amsterdam", "Rotterdam", "Antwerp", "Hamburg", "Shanghai", "Singapore", "Los Angeles", "New York", "London",
            "Tokyo", "Dubai", "Hong Kong", "Sydney", "Melbourne", "Houston", "San Francisco", "Rio", "Buenos Aires",
            "Vancouver", "Seattle", "Barcelona", "Valencia", "Marseille", "Athens", "Cape Town", "Mumbai", "Chennai",
            "Kobe", "Osaka", "Manila", "Jakarta", "Durban", "Colombo", "Istanbul", "Jeddah", "Auckland", "Copenhagen",
            "Stockholm", "Gothenburg", "Lisbon", "Dublin", "Montreal", "Halifax", "Doha", "Abu Dhabi", "Karachi", "Lagos",
            "Dakar", "Casablanca", "Genoa"
    };


    private final String[] portNames2 = {
            "Port", "Harbor", "Terminal", "Quay", "Marina", "Pier", "Dock", "Bay", "Anchorage", "Freight Terminal",
            "Seaport", "Tradeport", "Cargo Hub", "Logistics Hub", "Shipyard", "Container Terminal", "Fishing Harbor",
            "Industrial Port", "Maritime Terminal", "Breakwater", "Deepwater Port", "Offshore Terminal", "Inner Harbor",
            "Outer Harbor", "Coastal Port", "Trade Hub", "Transit Port", "Naval Base", "Ocean Terminal", "Shipping Dock"
    };

    private final String[] commonCallPurposes = {
            "Loading", "Discharging", "Discharging and loading"
    };

    private final String[] rareCallPurposes = {
            "Repairs and Maintenance", "Crew Change", "Supplies Delivery", "Medical Emergency", "Inspection",
            "Customs Clearance", "Anchorage", "Fishing Operations", "Refueling", "Waste Disposal", "Ballast Water Exchange",
            "Ship-to-Ship Transfer", "Awaiting Orders", "Weather Shelter", "Layover", "Dry Dock Entry", "Towing Operations",
            "Pilot Boarding", "Surveying Operations", "Research Activities", "Training Exercises", "Rescue Operations",
            "Military Exercises", "Humanitarian Aid Delivery", "Construction Support", "Salvage Operations",
            "Decommissioning", "Port Relocation", "Harbor Dredging Support", "Pipeline Maintenance", "Subsea Equipment Deployment",
            "Tourism and Leisure Activities", "Event Hosting", "Wildlife Observation", "Yard Delivery", "Navigation Testing",
            "Communication Equipment Repair", "Document Handover", "Emergency Assistance", "Waste Water Discharge",
            "Storm Damage Assessment", "Hull Cleaning"
    };

    private final String[] remarks = {
            "Delayed due to weather conditions", "Priority berthing requested", "Hazardous cargo on board",
            "Pilot assistance needed", "Tugboat support required",
            "No stevedoring services available", "Customs inspection scheduled", "Draft exceeds harbor limit",
            "Night berthing required", "Anchorage area congested", "Waiting for tide clearance",
            "Crew medical emergency", "Repairs expected to take 48 hours", "Awaiting spare parts delivery",
            "Fueling operation delay", "Insufficient storage facilities", "Cargo damage reported",
            "Live animals on board", "Crew change completed successfully", "Port state control inspection pending",
            "Awaiting final clearance from authorities", "Engine malfunction reported",
            "Underwater hull inspection scheduled",
            "Rescue boat launched for assistance", "Communication systems malfunctioning",
            "Heavy fog delaying operations", "Permission granted for extended stay", "Requested berth unavailable",
            "No shore power connection available", "Container stacking issue reported",
            "Ballast water sampling conducted", "No hazardous materials declaration", "Deviated from original ETA",
            "Additional mooring lines required", "Navigational equipment calibration scheduled",
            "Discrepancy in cargo manifest", "Lashing materials required", "Surveyor onboard for inspection",
            "All holds cleared for discharge", "Vessel rerouted to alternative berth", "Extra security measures in place",
            "Restricted area access required", "Excessive vibration in machinery reported", "Maintenance personnel onboard",
            "Crew training session in progress", "Waiting for additional lighters", "Cargo fumigation required",
            "Port congestion surcharge applied", "Berthing delayed by port strike", "Environmental inspection underway",
            "Dockside crane unavailable", "Customs officer not present", "High winds affecting operations",
            "Emergency drill conducted successfully", "Reefer container malfunction reported", "Safety audit passed",
            "Extra fees for oversized cargo", "Fire safety equipment inspected"
    };

    private final String[] cargoOperationsNotes = {
            "Operation started on schedule", "Delayed due to adverse weather", "Awaiting cargo documents",
            "Customs clearance pending", "Stevedores not yet available", "Equipment malfunction causing delay",
            "Tugboats assisting with final positioning", "Safety checks in progress", "Vessel not yet secured to berth",
            "Awaiting pilot approval", "Cargo readiness verification ongoing", "Shore power connection required first",
            "Insufficient workforce available", "Shift change causing slight delay",
            "Inspection by authorities underway", "Delay due to high tide requirements",
            "Lashing and securing operations required", "Cargo manifest discrepancy identified",
            "No crane operators currently available", "Awaiting additional handling equipment",
            "Hold ventilation in progress", "Dangerous goods inspection ongoing", "Hatch covers not yet opened",
            "Onboard sampling for hazardous materials", "Ballast water adjustment in progress",
            "Mechanical failure in onboard crane", "Reefer cargo pre-cooling ongoing",
            "Customs X-ray scanning in progress",
            "Awaiting confirmation from consignee", "Dock congestion delaying start",
            "Cargo misalignment detected in hold", "Awaiting spare parts for equipment",
            "Crew safety briefing in progress", "Dockside lighting insufficient for night operations",
            "Revised stowage plan being finalized", "Awaiting tank cleaning completion",
            "Barge not yet in position for transfer", "Storm surge delaying operations",
            "Anchor not yet lifted for repositioning", "Port authorities conducting emergency drill",
            "Berth equipment maintenance ongoing", "Vessel berthing delayed due to priority traffic",
            "Awaiting additional containers from yard", "Shift supervisor approval required",
            "Inspection of lifting gear underway", "Awaiting arrival of specialized cargo handlers",
            "Delay due to miscommunication of start time", "Fire safety drill delaying operations",
            "Final approval from port operations pending", "Additional paperwork requested by authorities",
            "Hatch cleaning in progress", "Diver inspection of propeller completed",
            "Environmental inspection delaying start", "Cargo labeling and tagging ongoing",
            "Awaiting final crew readiness report", "Confirmation of fuel levels required",
            "High wind conditions affecting crane operations"
    };

    private final String[] shipTypes = {
            "Bulk Carrier", "Container Ship", "General Cargo Ship", "Oil Tanker", "Chemical Tanker", "LNG Carrier",
            "LPG Carrier", "Tugboat", "Offshore Supply Vessel", "Cable Layer", "Patrol Boat", "Coast Guard Vessel", "Pilot Boat"
    };

    public String companyName() {
        return companyNameFirstWord[(int) (Math.random() * companyNameFirstWord.length)] + " " +
                companyNameLastWord[(int) (Math.random() * companyNameLastWord.length)] + " " +
                companySuffixes[(int) (Math.random() * companySuffixes.length)];
    }

    public String vesselName() {
        return vesselFirstWord[(int) (Math.random() * vesselFirstWord.length)] + " " + vesselLastWord[(int) (Math.random() * vesselLastWord.length)];
    }

    public String callSign() {
        return "ABC" + (int) (Math.random() * 1000);
    }

    public String nationalityCode() {
        return nationalityCodes[(int) (Math.random() * nationalityCodes.length)];
    }

    public String portName() {
        return portNames1[(int) (Math.random() * portNames1.length)] + " " + portNames2[(int) (Math.random() * portNames2.length)];
    }

    public String purpose() {
        return Math.random() > 0.8
                ? rareCallPurposes[(int) (Math.random() * rareCallPurposes.length)]
                : commonCallPurposes[(int) (Math.random() * commonCallPurposes.length)];
    }

    public String remarks() {
        return remarks[(int) (Math.random() * remarks.length)];
    }

    public String cargoOperationsNotes() {
        return cargoOperationsNotes[(int) (Math.random() * cargoOperationsNotes.length)];
    }

    public String shipType() {
        return shipTypes[(int) (Math.random() * shipTypes.length)];
    }
}

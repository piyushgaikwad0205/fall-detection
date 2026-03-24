package com.example.sos;

public class EmergencyConfig {
    // Testing Mode - Set to false for production
    public static final boolean TESTING_MODE = true;
    public static final String TEST_NUMBER = "+919226144288";

    // Emergency Authority Numbers (Production)
    public static final String POLICE_NUMBER = "100";
    public static final String AMBULANCE_NUMBER = "102";
    public static final String FIRE_NUMBER = "101";
    public static final String DISASTER_NUMBER = "108";
    public static final String GAS_LEAK_NUMBER = "1906";

    // Emergency Types
    public static final String TYPE_POLICE = "POLICE";
    public static final String TYPE_DOCTOR = "DOCTOR";
    public static final String TYPE_AMBULANCE = "AMBULANCE";
    public static final String TYPE_ACCIDENT = "ACCIDENT";
    public static final String TYPE_FIRE = "FIRE";
    public static final String TYPE_DISASTER = "DISASTER";
    public static final String TYPE_GAS_LEAK = "GAS_LEAK";
    public static final String TYPE_GENERAL = "GENERAL";

    // Editable SOS Types
    public static final String TYPE_SOS_MEDICAL = "SOS_MEDICAL";
    public static final String TYPE_SOS_CONTACTS = "SOS_CONTACTS";
    public static final String TYPE_SOS_KEYWORDS = "SOS_KEYWORDS";

    public static String getEmergencyNumber(String type) {
        if (TESTING_MODE) {
            return TEST_NUMBER;
        }

        switch (type) {
            case TYPE_POLICE:
                return POLICE_NUMBER;
            case TYPE_AMBULANCE:
            case TYPE_ACCIDENT:
            case TYPE_DOCTOR:
                return AMBULANCE_NUMBER;
            case TYPE_FIRE:
                return FIRE_NUMBER;
            case TYPE_DISASTER:
                return DISASTER_NUMBER;
            case TYPE_GAS_LEAK:
                return GAS_LEAK_NUMBER;
            default:
                return TEST_NUMBER;
        }
    }

    public static String formatEmergencyMessage(String type, UserProfile profile, String location,
            android.content.Context context) {
        String prefix = TESTING_MODE ? "[CRITICAL ALERT - TEST MODE]\n" : "";
        String timestamp = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
                .format(new java.util.Date());

        // SPECIAL CASE 1: Police Emergency
        if (type.equals(TYPE_POLICE)) {
            StringBuilder pb = new StringBuilder(prefix);
            pb.append("Immediate Police Assistance Required\n");

            pb.append("--- PERSON DETAILS ---\n");
            pb.append("Name: ").append(profile.name != null ? profile.name : "Unknown").append("\n");
            pb.append("Contact Number: ").append(profile.mobile != null ? profile.mobile : "N/A").append("\n");

            pb.append("--- CURRENT STATUS ---\n");
            pb.append("Live Location: ").append(location).append("\n");
            pb.append("Time: ").append(timestamp).append("\n");
            pb.append("Status: I am in danger. Please send police immediately.\n");

            pb.append("--- DEVICE STATUS ---\n");
            pb.append("Mobile Battery: ").append(profile.mobileBattery).append("%\n");
            if (profile.watchBattery > 0) {
                pb.append("Watch Battery: ").append(profile.watchBattery).append("%\n");
            }
            pb.append("📍 Live Tracking Enabled\n");
            pb.append("🎙 Emergency Recording Active\n");
            pb.append("🔴 Silent Alert Mode Enabled\n");
            pb.append("⚠ URGENT POLICE RESPONSE REQUIRED");
            return pb.toString();
        }

        // SPECIAL CASE 2: Fire Emergency
        if (type.equals(TYPE_FIRE)) {
            StringBuilder fb = new StringBuilder(prefix);
            fb.append("Immediate Fire Brigade Assistance Required\n");

            fb.append("--- PERSON DETAILS ---\n");
            fb.append("Name: ").append(profile.name != null ? profile.name : "Unknown").append("\n");
            fb.append("Contact Number: ").append(profile.mobile != null ? profile.mobile : "N/A").append("\n");

            fb.append("--- CURRENT STATUS ---\n");
            fb.append("Live Location: ").append(location).append("\n");
            fb.append("Time: ").append(timestamp).append("\n");
            fb.append("Status: Fire emergency detected. Immediate assistance required.\n");

            fb.append("--- DEVICE STATUS ---\n");
            fb.append("Mobile Battery: ").append(profile.mobileBattery).append("%\n");
            if (profile.watchBattery > 0) {
                fb.append("Watch Battery: ").append(profile.watchBattery).append("%\n");
            }
            fb.append("📍 Live Location Shared\n");
            fb.append("🚨 Emergency Alert Activated\n");
            fb.append("🔊 Loud Alert Mode Enabled\n");
            fb.append("⚠ URGENT FIRE BRIGADE RESPONSE REQUIRED");
            return fb.toString();
        }

        // SPECIAL CASE 3: Disaster Emergency
        if (type.equals(TYPE_DISASTER)) {
            StringBuilder db = new StringBuilder(prefix);
            db.append("🌪 DISASTER EMERGENCY ALERT\n");
            db.append("Immediate Disaster Response Assistance Required\n");

            db.append("--- PERSON DETAILS ---\n");
            db.append("Name: ").append(profile.name != null ? profile.name : "Unknown").append("\n");
            db.append("Contact Number: ").append(profile.mobile != null ? profile.mobile : "N/A").append("\n");

            db.append("--- CURRENT STATUS ---\n");
            db.append("Live Location: ").append(location).append("\n");
            db.append("Time: ").append(timestamp).append("\n");
            db.append("Status: I am affected by a disaster situation. Immediate rescue assistance required.\n");

            db.append("--- DEVICE STATUS ---\n");
            db.append("Mobile Battery: ").append(profile.mobileBattery).append("%\n");
            if (profile.watchBattery > 0) {
                db.append("Watch Battery: ").append(profile.watchBattery).append("%\n");
            }
            db.append("📍 Live Location Tracking Enabled\n");
            db.append("🚨 Emergency Signal Activated\n");
            db.append("📡 Network Status: ").append(profile.networkStatus != null ? profile.networkStatus : "Stable")
                    .append("\n");
            db.append("⚠ URGENT DISASTER RESPONSE REQUIRED\n");
            db.append("⚠ Rescue Team Assistance Needed");
            return db.toString();
        }

        // SPECIAL CASE 4: Gas Leak Emergency
        if (type.equals(TYPE_GAS_LEAK)) {
            StringBuilder gb = new StringBuilder(prefix);
            gb.append("☣ GAS LEAK EMERGENCY ALERT\n");
            gb.append("Immediate Emergency Response Required\n");

            gb.append("--- PERSON DETAILS ---\n");
            gb.append("Name: ").append(profile.name != null ? profile.name : "Unknown").append("\n");
            gb.append("Contact Number: ").append(profile.mobile != null ? profile.mobile : "N/A").append("\n");

            gb.append("--- CURRENT STATUS ---\n");
            gb.append("Live Location: ").append(location).append("\n");
            gb.append("Time: ").append(timestamp).append("\n");
            gb.append("Status: Suspected gas leak detected. Immediate assistance required.\n");

            gb.append("--- DEVICE STATUS ---\n");
            gb.append("Mobile Battery: ").append(profile.mobileBattery).append("%\n");
            if (profile.watchBattery > 0) {
                gb.append("Watch Battery: ").append(profile.watchBattery).append("%\n");
            }
            gb.append("📍 Live Location Shared\n");
            gb.append("🚨 Emergency Alert Activated\n");
            gb.append("🔇 Silent Mode Enabled\n");
            gb.append("⚠ URGENT GAS LEAK RESPONSE REQUIRED\n");
            gb.append("⚠ Potential Hazardous Situation");
            return gb.toString();
        }

        // SPECIAL CASE 5: Critical Medical Alert
        if (type.equals(TYPE_AMBULANCE) || type.equals(TYPE_SOS_MEDICAL)
                || (profile.heartRate > 0 && (profile.heartRate < 70 || profile.heartRate > 100))) {
            StringBuilder mb = new StringBuilder(prefix);
            String hrType = (profile.heartRate > 100) ? "HIGH"
                    : (profile.heartRate < 70 && profile.heartRate > 0) ? "LOW" : "ABNORMAL";

            mb.append("🚨 MEDICAL EMERGENCY - ").append(hrType).append(" HEART RATE\n");
            mb.append("Heart Rate: ").append(profile.heartRate > 0 ? profile.heartRate : "--")
                    .append(" BPM (CRITICAL)\n\n");

            mb.append("--- MEDICAL INFO ---\n");
            mb.append("Name: ").append(profile.name != null ? profile.name : "N/A").append("\n");
            mb.append("Blood: ").append(profile.bloodType != null ? profile.bloodType : "N/A").append("\n");
            mb.append("Allergies: ").append(
                    profile.allergies != null && !profile.allergies.isEmpty() ? profile.allergies : "None Reported")
                    .append("\n");
            mb.append("Conditions: ")
                    .append(profile.medicalConditions != null && !profile.medicalConditions.isEmpty()
                            ? profile.medicalConditions
                            : "None Reported")
                    .append("\n");
            mb.append("Meds: ").append(
                    profile.medicines != null && !profile.medicines.isEmpty() ? profile.medicines : "None Reported")
                    .append("\n\n");

            mb.append("--- BATTERY STATUS ---\n");
            mb.append("Mobile: ").append(profile.mobileBattery).append("%\n");
            if (profile.watchBattery > 0) {
                mb.append("Watch: ").append(profile.watchBattery).append("%\n");
            }
            mb.append("\nLocation: ").append(location).append("\n\n");
            mb.append("IMMEDIATE MEDICAL ATTENTION REQUIRED!");
            return mb.toString();
        }

        // DEFAULT CASE: General SOS (User Requested Format)
        StringBuilder sb = new StringBuilder(prefix);
        sb.append("🆘 EMERGENCY ALERT\n");
        sb.append("This is an automated emergency message.\n");

        sb.append("--- PERSON DETAILS ---\n");
        sb.append("Name: ").append(profile.name != null ? profile.name : "Sagar Gajbhar").append("\n");
        sb.append("Contact Number: ").append(profile.mobile != null ? profile.mobile : "N/A").append("\n");

        sb.append("--- CURRENT STATUS ---\n");
        sb.append("Live Location: ").append(location).append("\n");
        sb.append("Time: ").append(timestamp).append("\n");
        sb.append("Status: I am in an emergency situation. Please contact me immediately or reach my location.\n");

        sb.append("--- DEVICE STATUS ---\n");
        sb.append("Mobile Battery: ").append(profile.mobileBattery).append("%\n");
        if (profile.watchBattery > 0) {
            sb.append("Watch Battery: ").append(profile.watchBattery).append("%\n");
        }
        sb.append("📍 Live Location Tracking Enabled\n");
        sb.append("📞 Please Call Me Immediately\n");
        sb.append("🚨 Emergency Mode Activated\n");
        sb.append("⚠ If you cannot reach me, please inform local authorities.");

        return sb.toString();
    }

    public static class UserProfile {
        public String name = "";
        public String age = "";
        public String gender = "";
        public String mobile = "";
        public String emergencyContact = "";
        public String city = "";
        public String bloodType = "";
        public String allergies = "";
        public String medicalConditions = "";
        public String medicines = "";
        public int heartRate = 0;
        public int mobileBattery = 0;
        public int watchBattery = 0;
        public String spokenKeyword = "";
        public boolean isSuspicious = false;
        public String networkStatus = "Unknown";
    }
}

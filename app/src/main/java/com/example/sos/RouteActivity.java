package com.example.sos;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import androidx.cardview.widget.CardView;
import android.os.AsyncTask;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import android.widget.AutoCompleteTextView;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import java.net.URLEncoder;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.DocumentReference;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import android.location.Address;
import android.location.Geocoder;
import java.io.IOException;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.button.MaterialButton;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.graphics.drawable.Drawable;
import androidx.core.graphics.drawable.DrawableCompat;
import android.graphics.Color;
import java.io.File;
import java.util.HashMap;

public class RouteActivity extends AppCompatActivity {

    private MapView map;
    private FusedLocationProviderClient fusedLocationClient;
    private MaterialButton btnGetRoute, btnStartRoute, btnOpenMaps;
    private EditText etSource;
    private AutoCompleteTextView etDestination;
    private android.widget.ProgressBar progressBar;
    private GeoPoint currentLatLong;
    private GeoPoint destinationLatLong;
    private ArrayList<SimpleLocation> routePoints; // For Service
    private Polyline roadOverlay;
    private Marker destinationMarker;

    // UI Elements for Navigation Mode
    private android.view.View navLayout, inputLayout, routeSelectionLayout;
    private CardView cardFastest, cardSafest;
    private android.widget.TextView tvFastestInfo, tvSafestInfo;
    private MaterialButton btnStopPatrol;
    private com.google.android.material.floatingactionbutton.FloatingActionButton fabRecenter;

    // Route Selection State
    private Polyline fastestOverlay, safestOverlay;
    private ArrayList<SimpleLocation> fastestPoints, safestPoints;
    private boolean isSafestSelected = false;

    // Mock Hazard Zones (Safety Data)
    private static class HazardZone {
        GeoPoint point;
        double radius; // in meters
        String type;

        HazardZone(double lat, double lon, double rad, String t) {
            this.point = new GeoPoint(lat, lon);
            this.radius = rad;
            this.type = t;
        }
    }

    private List<HazardZone> hazardZones = new ArrayList<>();

    // Issue Reporting State
    private String currentImagePath = "";
    private Uri photoUri;
    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_IMAGE_PICK = 102;
    private ImageView dialogImageView;
    private DatabaseHelper dbHelper;
    private GeoPoint reportLocation;

    // Mock Data System (Nagpur specific)
    private static final boolean USE_MOCK_DATA = true;
    private List<HashMap<String, String>> mockIssues = new ArrayList<>();

    private FirebaseFirestore firestore;
    private ArrayList<SafetyIssue> approvedIssues = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firestore = FirebaseFirestore.getInstance();
        // OSM Configuration
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));

        setContentView(R.layout.activity_route);

        dbHelper = new DatabaseHelper(this);
        map = findViewById(R.id.map);
        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);
        map.setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK); // White Theme Default

        // Initialize systems
        if (USE_MOCK_DATA)
            initMockData();

        // Show existing reported issues
        // Load real-time issues
        listenForApprovedIssues();

        etSource = findViewById(R.id.etSource);
        etDestination = findViewById(R.id.etDestination);

        setupDestinationSearch();

        btnGetRoute = findViewById(R.id.btnGetRoute);
        btnStartRoute = findViewById(R.id.btnStartRoute);
        btnOpenMaps = findViewById(R.id.btnOpenMaps);
        progressBar = findViewById(R.id.progressBar);

        // New UI Elements
        navLayout = findViewById(R.id.navLayout);
        inputLayout = findViewById(R.id.inputLayout);
        btnStopPatrol = findViewById(R.id.btnStopPatrol);
        fabRecenter = findViewById(R.id.fabRecenter);
        routeSelectionLayout = findViewById(R.id.routeSelectionLayout);
        cardFastest = findViewById(R.id.cardFastest);
        cardSafest = findViewById(R.id.cardSafest);
        tvFastestInfo = findViewById(R.id.tvFastestInfo);
        tvSafestInfo = findViewById(R.id.tvSafestInfo);

        // Initialize Mock Hazard Zones
        initHazardZones();
        showHazardAreas();

        // Route Selection Listeners
        cardFastest.setOnClickListener(v -> selectRoute(false));
        cardSafest.setOnClickListener(v -> selectRoute(true));

        findViewById(R.id.fabReport).setOnClickListener(v -> {
            if (currentLatLong != null) {
                reportLocation = currentLatLong;
                openCamera();
            } else {
                Toast.makeText(this, "Current location not fixed yet", Toast.LENGTH_SHORT).show();
            }
        });

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        getCurrentLocation();

        // Restore active route state if any
        restoreRouteState();

        // Handle Map Clicks for Destination
        MapEventsReceiver mReceive = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (navLayout.getVisibility() == android.view.View.VISIBLE)
                    return false; // Ignore clicks in nav mode

                setDestination(p, null, true);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                if (navLayout.getVisibility() == android.view.View.VISIBLE)
                    return false;
                reportLocation = p;
                openCamera();
                return true;
            }
        };
        map.getOverlays().add(new MapEventsOverlay(mReceive));

        btnGetRoute.setOnClickListener(v -> {
            String destText = etDestination.getText().toString().trim();

            if (currentLatLong == null) {
                Toast.makeText(RouteActivity.this, "Detecting current location... Please wait.", Toast.LENGTH_SHORT)
                        .show();
                getCurrentLocation();
                return;
            }

            if (destText.isEmpty() && destinationLatLong == null) {
                Toast.makeText(RouteActivity.this, "Please enter destination or tap on map", Toast.LENGTH_SHORT).show();
                return;
            }

            // Resolve Destination Address if needed
            new Thread(() -> {
                // Determine destination point
                GeoPoint finalEnd = destinationLatLong;

                if (finalEnd == null && !destText.isEmpty()) {
                    finalEnd = getGeoPointFromAddress(destText);
                }

                if (finalEnd == null) {
                    runOnUiThread(() -> Toast
                            .makeText(RouteActivity.this, "Could not resolve destination location", Toast.LENGTH_SHORT)
                            .show());
                    return;
                }

                // Update map marker if it was typed
                if (destinationLatLong == null) {
                    destinationLatLong = finalEnd;
                    GeoPoint finalEndForMarker = finalEnd;
                    runOnUiThread(() -> {
                        Marker endMarker = new Marker(map);
                        endMarker.setPosition(finalEndForMarker);
                        endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                        endMarker.setTitle("Destination");
                        map.getOverlays().add(endMarker);
                        map.invalidate();
                        map.getController().animateTo(finalEndForMarker);
                    });
                }

                GeoPoint finalStart = currentLatLong;
                GeoPoint effectiveFinalEnd = finalEnd;
                runOnUiThread(() -> fetchRoute(finalStart, effectiveFinalEnd));
            }).start();
        });

        btnStartRoute.setOnClickListener(v -> startSafeRouteService());

        // Nav Mode Listeners
        if (btnStopPatrol != null) {
            btnStopPatrol.setOnClickListener(v -> stopSafeRouteService());
        }
        if (fabRecenter != null) {
            fabRecenter.setOnClickListener(v -> {
                if (currentLatLong != null)
                    map.getController().animateTo(currentLatLong);
            });
        }

        // Handle External Navigation Intent
        if (getIntent().hasExtra("DEST_LAT") && getIntent().hasExtra("DEST_LON")) {
            double dLat = getIntent().getDoubleExtra("DEST_LAT", 0);
            double dLon = getIntent().getDoubleExtra("DEST_LON", 0);
            String dName = getIntent().getStringExtra("DEST_NAME");

            destinationLatLong = new GeoPoint(dLat, dLon);
            etDestination.setText(dName != null ? dName : String.format("%.4f, %.4f", dLat, dLon));

            // Marker
            Marker endMarker = new Marker(map);
            endMarker.setPosition(destinationLatLong);
            endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            endMarker.setTitle("Destination");
            map.getOverlays().add(endMarker);
        }
    }

    private boolean shouldAutoRoute = false;

    @Override
    protected void onResume() {
        super.onResume();
        if (getIntent().hasExtra("DEST_LAT")) {
            shouldAutoRoute = true;
        }
    }

    // ... (Keep existing methods getCurrentLocation, fetchRoute, parseOSRMRoute)
    // ...

    private void startSafeRouteService() {
        if (new DatabaseHelper(this).count() == 0) {
            Toast.makeText(this, "Please verify trusted contacts first!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, RegisterNumberActivity.class));
            return;
        }

        if (routePoints == null || routePoints.isEmpty())
            return;

        Toast.makeText(this, "Starting Safe Patrol...", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, ServiceMine.class);
        intent.setAction("START_ROUTE");
        intent.putParcelableArrayListExtra("route_points", routePoints);
        startService(intent);

        saveRouteState();

        // Switch UI to Navigation Mode
        if (inputLayout != null)
            inputLayout.setVisibility(android.view.View.GONE);
        if (navLayout != null)
            navLayout.setVisibility(android.view.View.VISIBLE);

        // Ensure White Theme
        map.setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK);

        Toast.makeText(this, "Patrol Started. Follow the route.", Toast.LENGTH_LONG).show();
        startFollowingUser();
    }

    private void stopSafeRouteService() {
        Intent intent = new Intent(this, ServiceMine.class);
        intent.setAction("STOP");
        startService(intent);

        clearRouteState();

        // Restore UI
        if (navLayout != null)
            navLayout.setVisibility(android.view.View.GONE);
        if (inputLayout != null)
            inputLayout.setVisibility(android.view.View.VISIBLE);

        // Remove Route Line
        if (fastestOverlay != null)
            map.getOverlays().remove(fastestOverlay);
        if (safestOverlay != null)
            map.getOverlays().remove(safestOverlay);
        if (roadOverlay != null)
            map.getOverlays().remove(roadOverlay);
        map.invalidate();

        Toast.makeText(this, "Patrol Stopped.", Toast.LENGTH_SHORT).show();
    }

    private void restoreRouteState() {
        android.content.SharedPreferences prefs = getSharedPreferences("SafeRoute", MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_active", false);
        if (isActive) {
            String routeStr = prefs.getString("active_route", "");
            if (!routeStr.isEmpty()) {
                routePoints = new ArrayList<>();
                ArrayList<GeoPoint> geoPoints = new ArrayList<>();
                String[] points = routeStr.split(";");
                for (String p : points) {
                    if (!p.isEmpty()) {
                        String[] latlon = p.split(",");
                        if (latlon.length == 2) {
                            double lat = Double.parseDouble(latlon[0]);
                            double lon = Double.parseDouble(latlon[1]);
                            routePoints.add(new SimpleLocation(lat, lon));
                            geoPoints.add(new GeoPoint(lat, lon));
                        }
                    }
                }

                // Draw Route
                if (roadOverlay != null)
                    map.getOverlays().remove(roadOverlay);
                roadOverlay = new Polyline();
                roadOverlay.setPoints(geoPoints);
                roadOverlay.setColor(0xFF0000FF);
                roadOverlay.setWidth(12f);
                map.getOverlays().add(0, roadOverlay);
                map.invalidate();

                // Set UI to Monitoring Mode
                if (inputLayout != null)
                    inputLayout.setVisibility(android.view.View.GONE);
                if (navLayout != null)
                    navLayout.setVisibility(android.view.View.VISIBLE);

                // Ensure White Theme
                map.setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK);

                startFollowingUser();
            }
        }
    }

    private void saveRouteState() {
        if (routePoints == null)
            return;
        StringBuilder sb = new StringBuilder();
        for (SimpleLocation loc : routePoints) {
            sb.append(loc.latitude).append(",").append(loc.longitude).append(";");
        }

        android.content.SharedPreferences prefs = getSharedPreferences("SafeRoute", MODE_PRIVATE);
        prefs.edit().putString("active_route", sb.toString()).putBoolean("is_active", true).apply();
    }

    private void clearRouteState() {
        getSharedPreferences("SafeRoute", MODE_PRIVATE).edit().clear().apply();
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[] { Manifest.permission.ACCESS_FINE_LOCATION }, 1);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                currentLatLong = new GeoPoint(location.getLatitude(), location.getLongitude());
                map.getController().setCenter(currentLatLong);

                Marker startMarker = new Marker(map);
                startMarker.setPosition(currentLatLong);
                startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                startMarker.setTitle("Me");
                map.getOverlays().add(startMarker);

                // Auto-fill address
                getAddressFromLocation(currentLatLong, etSource);

                // Refresh Hazard Zones near user
                initHazardZones();
                showHazardAreas();

                if (shouldAutoRoute && destinationLatLong != null) {
                    shouldAutoRoute = false; // Reset to avoid re-triggering
                    fetchRoute(currentLatLong, destinationLatLong);
                }
            }
        });
    }

    @SuppressLint("StaticFieldLeak")
    private void fetchRoute(GeoPoint start, GeoPoint end) {
        fetchRoute(start, end, null);
    }

    private void fetchRoute(GeoPoint start, GeoPoint end, GeoPoint via) {
        btnGetRoute.setVisibility(android.view.View.INVISIBLE);
        progressBar.setVisibility(android.view.View.VISIBLE);

        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... voids) {
                try {
                    // OSRM Url: Start;[Via;]End
                    String points = start.getLongitude() + "," + start.getLatitude();
                    if (via != null) {
                        points += ";" + via.getLongitude() + "," + via.getLatitude();
                    }
                    points += ";" + end.getLongitude() + "," + end.getLatitude();

                    String urlString = "http://router.project-osrm.org/route/v1/driving/" + points +
                            "?overview=full&geometries=geojson&alternatives=true";

                    URL url = new URL(urlString);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);

                    int responseCode = conn.getResponseCode();
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder result = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            result.append(line);
                        }
                        return result.toString();
                    } else {
                        return null;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(String result) {
                progressBar.setVisibility(android.view.View.GONE);
                btnGetRoute.setVisibility(android.view.View.VISIBLE);

                if (result != null) {
                    parseOSRMRoute(result, via != null);
                } else {
                    Toast.makeText(RouteActivity.this, "Route Fetch Failed: Check Internet or Try Again",
                            Toast.LENGTH_LONG).show();
                }
            }
        }.execute();
    }

    private void parseOSRMRoute(String jsonResponse, boolean isForcedAlternative) {
        try {
            JSONObject json = new JSONObject(jsonResponse);
            JSONArray routes = json.getJSONArray("routes");

            if (routes.length() == 0) {
                Toast.makeText(this, "No route found.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Clear previous overlays
            if (fastestOverlay != null)
                map.getOverlays().remove(fastestOverlay);
            if (safestOverlay != null)
                map.getOverlays().remove(safestOverlay);
            if (roadOverlay != null)
                map.getOverlays().remove(roadOverlay);

            // 1. Process Fastest Route (Always index 0 in OSRM)
            if (!isForcedAlternative) {
                JSONObject routeFastest = routes.getJSONObject(0);
                fastestPoints = extractRoutePoints(routeFastest);
                double fastestDuration = routeFastest.getDouble("duration") / 60.0;
                double fastestRisk = calculateRiskScore(fastestPoints);

                fastestOverlay = createPolyline(fastestPoints, 0xFF1976D2); // Blue
                map.getOverlays().add(0, fastestOverlay);
                tvFastestInfo.setText(String.format(Locale.US, "%.1f min | Risk: %.1f", fastestDuration, fastestRisk));

                // If only 1 route found and it's not a forced one, force a detour for safest
                if (routes.length() == 1) {
                    // Create detour waypoint: Midpoint + offset
                    double vLat = (currentLatLong.getLatitude() + destinationLatLong.getLatitude()) / 2 + 0.01;
                    double vLon = (currentLatLong.getLongitude() + destinationLatLong.getLongitude()) / 2 + 0.01;
                    fetchRoute(currentLatLong, destinationLatLong, new GeoPoint(vLat, vLon));
                    // Don't finish yet, let the second call handle Safest
                    return;
                }
            }

            // 2. Process Safest Route
            int safestIndex = 0;
            double minRisk = Double.MAX_VALUE;

            for (int i = 0; i < routes.length(); i++) {
                ArrayList<SimpleLocation> points = extractRoutePoints(routes.getJSONObject(i));
                double risk = calculateRiskScore(points);
                if (risk < minRisk) {
                    minRisk = risk;
                    safestIndex = i;
                }
            }

            JSONObject routeSafest = routes.getJSONObject(safestIndex);
            safestPoints = extractRoutePoints(routeSafest);
            double safestDuration = routeSafest.getDouble("duration") / 60.0;

            safestOverlay = createPolyline(safestPoints, 0xFF388E3C); // Green
            map.getOverlays().add(0, safestOverlay);
            tvSafestInfo.setText(String.format(Locale.US, "%.1f min | Risk: %.1f", safestDuration, minRisk));

            // Default selection: Safest
            selectRoute(true);
            routeSelectionLayout.setVisibility(android.view.View.VISIBLE);
            btnStartRoute.setEnabled(true);
            btnStartRoute.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF4CAF50));

            // Zoom to fit (use points from both routes to ensure both are visible)
            ArrayList<GeoPoint> zoomPoints = new ArrayList<>();
            if (fastestPoints != null)
                for (SimpleLocation sl : fastestPoints)
                    zoomPoints.add(new GeoPoint(sl.latitude, sl.longitude));
            if (safestPoints != null)
                for (SimpleLocation sl : safestPoints)
                    zoomPoints.add(new GeoPoint(sl.latitude, sl.longitude));

            if (!zoomPoints.isEmpty()) {
                org.osmdroid.util.BoundingBox boundingBox = org.osmdroid.util.BoundingBox.fromGeoPoints(zoomPoints);
                map.zoomToBoundingBox(boundingBox, true, 100);
            }

            Toast.makeText(this, "Routes Found! Select preferred option.", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error parsing route options.", Toast.LENGTH_SHORT).show();
        }
    }

    private ArrayList<SimpleLocation> extractRoutePoints(JSONObject routeObj) throws Exception {
        ArrayList<SimpleLocation> points = new ArrayList<>();
        JSONObject geometry = routeObj.getJSONObject("geometry");
        JSONArray coordinates = geometry.getJSONArray("coordinates");
        for (int i = 0; i < coordinates.length(); i++) {
            JSONArray coord = coordinates.getJSONArray(i);
            points.add(new SimpleLocation(coord.getDouble(1), coord.getDouble(0)));
        }
        return points;
    }

    private Polyline createPolyline(ArrayList<SimpleLocation> points, int color) {
        Polyline polyline = new Polyline();
        ArrayList<GeoPoint> geoPoints = new ArrayList<>();
        for (SimpleLocation sl : points)
            geoPoints.add(new GeoPoint(sl.latitude, sl.longitude));
        polyline.setPoints(geoPoints);
        polyline.setColor(color);
        polyline.setWidth(14f);
        return polyline;
    }

    private void selectRoute(boolean safest) {
        isSafestSelected = safest;
        if (safest) {
            routePoints = safestPoints;
            roadOverlay = safestOverlay;
            cardSafest.setCardElevation(8f);
            cardSafest.setCardBackgroundColor(0xFFE8F5E9); // Light Green
            cardFastest.setCardElevation(2f);
            cardFastest.setCardBackgroundColor(0xFFFFFFFF);

            if (fastestOverlay != null)
                fastestOverlay.getOutlinePaint().setAlpha(77); // 0.3 * 255 ≈ 77
            if (safestOverlay != null) {
                safestOverlay.getOutlinePaint().setAlpha(255);
                safestOverlay.setEnabled(true);
            }
        } else {
            routePoints = fastestPoints;
            roadOverlay = fastestOverlay;
            cardFastest.setCardElevation(8f);
            cardFastest.setCardBackgroundColor(0xFFE3F2FD); // Light Blue
            cardSafest.setCardElevation(2f);
            cardSafest.setCardBackgroundColor(0xFFFFFFFF);

            if (safestOverlay != null)
                safestOverlay.getOutlinePaint().setAlpha(77);
            if (fastestOverlay != null)
                fastestOverlay.getOutlinePaint().setAlpha(255);
        }
        map.invalidate();
    }

    private void initHazardZones() {
        // Add some mock high-incident areas near current location if possible,
        // or general demo points
        hazardZones.clear();
        if (currentLatLong != null) {
            // Random points relative to current location for demo
            hazardZones.add(new HazardZone(currentLatLong.getLatitude() + 0.005, currentLatLong.getLongitude() + 0.005,
                    300, "High Crime Area"));
            hazardZones.add(new HazardZone(currentLatLong.getLatitude() - 0.008, currentLatLong.getLongitude() + 0.002,
                    400, "Historical Incidents"));
            hazardZones.add(new HazardZone(currentLatLong.getLatitude() + 0.002, currentLatLong.getLongitude() - 0.006,
                    250, "Frequent Accidents"));
        }
    }

    private void showHazardAreas() {
        for (HazardZone zone : hazardZones) {
            org.osmdroid.views.overlay.Polygon circle = new org.osmdroid.views.overlay.Polygon();
            circle.setPoints(org.osmdroid.views.overlay.Polygon.pointsAsCircle(zone.point, zone.radius));
            circle.setFillColor(0x33FF0000); // Translucent Red
            circle.setStrokeColor(0xAAFF0000);
            circle.setStrokeWidth(2f);
            circle.setTitle(zone.type);
            map.getOverlays().add(circle);
        }
        map.invalidate();
    }

    private double calculateRiskScore(ArrayList<SimpleLocation> points) {
        double risk = 0;

        // 1. Check against static Hazard Zones
        for (SimpleLocation p : points) {
            for (HazardZone zone : hazardZones) {
                float[] dist = new float[1];
                android.location.Location.distanceBetween(p.latitude, p.longitude, zone.point.getLatitude(),
                        zone.point.getLongitude(), dist);
                if (dist[0] < zone.radius) {
                    risk += 2.0; // Static hazard weight
                }
            }
        }

        // 2. Check against Approved Issues from Firestore
        for (SimpleLocation p : points) {
            for (SafetyIssue issue : approvedIssues) {
                float[] dist = new float[1];
                android.location.Location.distanceBetween(p.latitude, p.longitude, issue.getLatitude(),
                        issue.getLongitude(), dist);
                if (dist[0] < 200) { // 200m radius for reported problems
                    String severity = issue.getSeverity();
                    if ("HIGH".equals(severity))
                        risk += 10.0;
                    else if ("MEDIUM".equals(severity))
                        risk += 5.0;
                    else
                        risk += 2.0; // LOW
                }
            }
        }
        return risk;
    }

    private void showReportIssueDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_report_issue, null);
        builder.setView(view);

        dialogImageView = view.findViewById(R.id.ivReportImage);
        MaterialButton btnCapture = view.findViewById(R.id.btnCaptureImage);
        TextInputEditText etTitle = view.findViewById(R.id.etIssueTitle);
        TextInputEditText etDesc = view.findViewById(R.id.etIssueDesc);
        Spinner spinnerSeverity = view.findViewById(R.id.spinnerSeverity);
        MaterialButton btnSubmit = view.findViewById(R.id.btnSubmitReport);
        MaterialButton btnCancel = view.findViewById(R.id.btnCancelReport);

        String[] severities = { "HIGH", "MEDIUM", "LOW" };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, severities);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSeverity.setAdapter(adapter);
        spinnerSeverity.setSelection(1); // Default to MEDIUM

        Dialog dialog = builder.create();

        // Pre-populate image if already taken
        if (!currentImagePath.isEmpty() && dialogImageView != null) {
            Bitmap bitmap = BitmapFactory.decodeFile(currentImagePath);
            dialogImageView.setImageBitmap(bitmap);
        }

        dialog.show();

        btnCapture.setOnClickListener(v -> openCamera());

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();
            String severity = spinnerSeverity.getSelectedItem().toString();

            if (title.isEmpty()) {
                Toast.makeText(this, "Please enter a title", Toast.LENGTH_SHORT).show();
                return;
            }

            String userEmail = FirebaseAuth.getInstance().getCurrentUser() != null
                    ? FirebaseAuth.getInstance().getCurrentUser().getEmail()
                    : "Anonymous";

            SafetyIssue issue = new SafetyIssue(title, desc, reportLocation.getLatitude(),
                    reportLocation.getLongitude(), currentImagePath, severity, userEmail);

            if (!currentImagePath.isEmpty()) {
                btnSubmit.setEnabled(false);
                btnSubmit.setText("Uploading...");
                CloudinaryHelper.uploadImage(currentImagePath, "reported_issues",
                        new CloudinaryHelper.UploadListener() {
                            @Override
                            public void onSuccess(String url, String publicId) {
                                issue.setCloudinaryUrl(url);
                                issue.setPublicId(publicId);
                                submitIssueToFirestore(issue, dialog);
                            }

                            @Override
                            public void onError(String error) {
                                Toast.makeText(RouteActivity.this,
                                        "Image upload failed, submitting without cloud backup.", Toast.LENGTH_SHORT)
                                        .show();
                                submitIssueToFirestore(issue, dialog);
                            }

                            @Override
                            public void onProgress(long bytes, long totalBytes) {
                            }
                        });
            } else {
                submitIssueToFirestore(issue, dialog);
            }
        });
    }

    private void submitIssueToFirestore(SafetyIssue issue, Dialog dialog) {
        firestore.collection("reported_issues").add(issue)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Issue Reported! Pending Admin Approval.", Toast.LENGTH_LONG).show();
                    if (dialog != null)
                        dialog.dismiss();
                    currentImagePath = "";
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to submit report.", Toast.LENGTH_SHORT).show();
                });
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            if (photoFile != null) {
                photoUri = FileProvider.getUriForFile(this, "com.example.sos.provider", photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new java.util.Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentImagePath = image.getAbsolutePath();
        return image;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            // After picture is taken, show the dialog to enter Title and Description
            showReportIssueDialog();
        }
    }

    private void showReportedIssuesMarkers() {
        // Clear logic for OSM markers: Usually remove all overlays that are markers
        ArrayList<org.osmdroid.views.overlay.Overlay> toRemove = new ArrayList<>();
        for (org.osmdroid.views.overlay.Overlay overlay : map.getOverlays()) {
            if (overlay instanceof Marker && !((Marker) overlay).getTitle().equals("Me")
                    && !((Marker) overlay).getTitle().equals("Destination")) {
                toRemove.add(overlay);
            }
        }
        map.getOverlays().removeAll(toRemove);

        for (SafetyIssue issue : approvedIssues) {
            Marker marker = new Marker(map);
            marker.setPosition(new GeoPoint(issue.getLatitude(), issue.getLongitude()));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

            marker.setTitle(issue.getTitle() + " [" + issue.getSeverity() + "]");
            marker.setSnippet(issue.getDescription());

            Drawable icon = getResources().getDrawable(R.drawable.ic_warning).getConstantState().newDrawable().mutate();
            int tintColor = Color.YELLOW;
            if ("HIGH".equals(issue.getSeverity()))
                tintColor = Color.RED;
            else if ("MEDIUM".equals(issue.getSeverity()))
                tintColor = 0xFFFFA500;

            DrawableCompat.setTint(icon, tintColor);
            marker.setIcon(icon);
            map.getOverlays().add(marker);
        }
        map.invalidate();
    }

    private void initMockData() {
        mockIssues.clear();
        addMock("Sitabuldi", "Group Harassment Reported", "21.1466", "79.0818", "HIGH", "Safety Zone Alert");
        addMock("Dharampeth", "Poor Street Lighting", "21.1396", "79.0664", "MEDIUM", "Visibility Issue");
        addMock("Sadar", "Frequent Chain Snatching", "21.1593", "79.0812", "HIGH", "Crime Alert");
        addMock("Civil Lines", "Road Construction Blockage", "21.1542", "79.0694", "LOW", "Minor Delay");
        addMock("Pratap Nagar", "Stalking Reported near Garden", "21.1219", "79.0645", "HIGH",
                "Police Patrol Required");
        addMock("Manish Nagar", "Waterlogging on Main Road", "21.0884", "79.0818", "MEDIUM", "Road Hazard");
        addMock("Hingna", "Factory Area - Desolate at Night", "21.1255", "79.0028", "MEDIUM", "Unsafe Area Hint");
        addMock("Trimurti Nagar", "Accident Slowdown", "21.1166", "79.0493", "LOW", "Traffic Issue");
        addMock("Nagpur Station", "High Density Alert", "21.1508", "79.0882", "MEDIUM", "Crowd Hazard");

        // New Additions
        addMock("IT Park", "Suspicious Activity near Gate", "21.1190", "79.0461", "HIGH", "Security Alert");
        addMock("Medical Square", "Major Traffic Congestion", "21.1278", "79.0965", "LOW", "Traffic Alert");
        addMock("Futala Lake", "Harassment at Promenade", "21.1492", "79.0435", "HIGH", "Anti-Social Activity");
        addMock("Ambazari", "Closed Perimeter Fence", "21.1293", "79.0431", "LOW", "Information");
        addMock("Kamptee Road", "Reckless Driving Reported", "21.1852", "79.0988", "MEDIUM", "Road Safety");
        addMock("Wardhaman Nagar", "Illegal Parking Block", "21.1500", "79.1174", "LOW", "Traffic Issue");
        addMock("Pardi", "Accident Spot - Road Damage", "21.1477", "79.1557", "MEDIUM", "Road Damage");
        addMock("Bajaj Nagar", "Chain Snatching Attempt", "21.1340", "79.0617", "HIGH", "Crime Alert");
        addMock("Khamla", "Unsafe Underpass at Night", "21.1096", "79.0645", "MEDIUM", "Safety Concern");
        addMock("Jaripatka", "Theft Reported in Market", "21.1866", "79.0888", "HIGH", "Security Alert");
        addMock("Koradi Road", "Construction Debris on Road", "21.2185", "79.0735", "LOW", "Construction");
        addMock("MIHAN", "Empty Streets - Lack of Patrol", "21.0667", "79.0528", "MEDIUM", "Safety Warning");
        addMock("VNIT", "Stray Dog Menace near Hostel", "21.1245", "79.0505", "LOW", "Public Nuance");
        addMock("Law College Square", "Harassment near Coaching Centers", "21.1448", "79.0660", "HIGH",
                "Safety Warning");
        addMock("Ramdaspeth", "Vandalism Reported", "21.1368", "79.0768", "MEDIUM", "Crime Spotted");
    }

    private void addMock(String area, String desc, String lat, String lon, String severity, String title) {
        HashMap<String, String> map = new HashMap<>();
        map.put("title", title + " (" + area + ")");
        map.put("desc", desc);
        map.put("lat", lat);
        map.put("lon", lon);
        map.put("severity", severity);
        map.put("is_mock", "true");
        mockIssues.add(map);
    }

    private void setupDestinationSearch() {
        etDestination.setOnItemClickListener((parent, view, position, id) -> {
            String selection = (String) parent.getItemAtPosition(position);
            // Nominatim search results are usually "Name, Address..."
            // We need to geocode this back to coordinates or store it in the object
            // For simplicity, we'll re-geocode or use the result from the suggestions list
            // if we made a custom object
            new AsyncTask<String, Void, GeoPoint>() {
                @Override
                protected GeoPoint doInBackground(String... params) {
                    return getGeoPointFromAddress(params[0]);
                }

                @Override
                protected void onPostExecute(GeoPoint p) {
                    if (p != null) {
                        setDestination(p, selection, false);
                    }
                }
            }.execute(selection);
        });

        etDestination.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 3) {
                    fetchLocationSuggestions(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void fetchLocationSuggestions(String query) {
        new AsyncTask<String, Void, List<String>>() {
            @Override
            protected List<String> doInBackground(String... params) {
                List<String> suggestions = new ArrayList<>();
                try {
                    String urlString = "https://nominatim.openstreetmap.org/search?q="
                            + URLEncoder.encode(params[0], "UTF-8") + "&format=json&limit=5";
                    URL url = new URL(urlString);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestProperty("User-Agent", "SOS-App-Safe-Route");
                    if (conn.getResponseCode() == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder result = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null)
                            result.append(line);
                        JSONArray array = new JSONArray(result.toString());
                        for (int i = 0; i < array.length(); i++) {
                            suggestions.add(array.getJSONObject(i).getString("display_name"));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return suggestions;
            }

            @Override
            protected void onPostExecute(List<String> suggestions) {
                if (!suggestions.isEmpty()) {
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(RouteActivity.this,
                            android.R.layout.simple_dropdown_item_1line, suggestions);
                    etDestination.setAdapter(adapter);
                    adapter.notifyDataSetChanged();
                }
            }
        }.execute(query);
    }

    private void setDestination(GeoPoint p, String address, boolean updateField) {
        destinationLatLong = p;

        // Remove old marker
        if (destinationMarker != null) {
            map.getOverlays().remove(destinationMarker);
        }

        // Add new marker
        destinationMarker = new Marker(map);
        destinationMarker.setPosition(p);
        destinationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        destinationMarker.setTitle("Destination");
        if (address != null)
            destinationMarker.setSnippet(address);
        map.getOverlays().add(destinationMarker);

        if (updateField) {
            if (address != null) {
                etDestination.setText(address);
            } else {
                getAddressFromLocation(p, etDestination);
            }
        }

        map.invalidate();
        map.getController().animateTo(p);
    }

    private android.widget.TextView tvDistanceRemaining;

    // ... inside onCreate or init ...
    // tvDistanceRemaining = findViewById(R.id.tvDistanceRemaining);

    private void startFollowingUser() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            return;

        tvDistanceRemaining = findViewById(R.id.tvDistanceRemaining);

        com.google.android.gms.location.LocationRequest request = new com.google.android.gms.location.LocationRequest.Builder(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 5000).build();

        fusedLocationClient.requestLocationUpdates(request, new com.google.android.gms.location.LocationCallback() {
            @Override
            public void onLocationResult(com.google.android.gms.location.LocationResult locationResult) {
                if (locationResult != null && locationResult.getLastLocation() != null) {
                    android.location.Location loc = locationResult.getLastLocation();
                    GeoPoint newLoc = new GeoPoint(loc.getLatitude(), loc.getLongitude());
                    map.getController().animateTo(newLoc);

                    // Update Distance Remaining
                    if (destinationLatLong != null && tvDistanceRemaining != null) {
                        float[] results = new float[1];
                        android.location.Location.distanceBetween(
                                loc.getLatitude(), loc.getLongitude(),
                                destinationLatLong.getLatitude(), destinationLatLong.getLongitude(),
                                results);
                        float distanceInMeters = results[0];

                        if (distanceInMeters < 1000) {
                            tvDistanceRemaining.setText(String.format(Locale.US, "%.0f m", distanceInMeters));
                        } else {
                            tvDistanceRemaining.setText(String.format(Locale.US, "%.1f km", distanceInMeters / 1000));
                        }
                    }
                }
            }
        }, android.os.Looper.getMainLooper());
    }

    private void getAddressFromLocation(GeoPoint point, EditText editText) {
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(RouteActivity.this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(point.getLatitude(), point.getLongitude(), 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    String addressText = address.getAddressLine(0);
                    runOnUiThread(() -> editText.setText(addressText));
                } else {
                    runOnUiThread(() -> editText.setText(String.format(Locale.getDefault(), "%.5f, %.5f",
                            point.getLatitude(), point.getLongitude())));
                }
            } catch (IOException e) {
                e.printStackTrace();
                runOnUiThread(() -> editText.setText(
                        String.format(Locale.getDefault(), "%.5f, %.5f", point.getLatitude(), point.getLongitude())));
            }
        }).start();
    }

    private GeoPoint getGeoPointFromAddress(String addressStr) {
        try {
            Geocoder geocoder = new Geocoder(RouteActivity.this, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocationName(addressStr, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                return new GeoPoint(address.getLatitude(), address.getLongitude());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void listenForApprovedIssues() {
        firestore.collection("reported_issues")
                .whereEqualTo("status", "Approved")
                .addSnapshotListener((value, error) -> {
                    if (error != null)
                        return;
                    if (value != null) {
                        approvedIssues.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            SafetyIssue issue = doc.toObject(SafetyIssue.class);
                            if (issue != null) {
                                issue.setId(doc.getId());
                                approvedIssues.add(issue);
                            }
                        }
                        showReportedIssuesMarkers();
                    }
                });
    }
}

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Date;

public class TravelPlanner extends JFrame {
    private JComboBox<String> cityFrom, cityTo, transportBox;
    private JSpinner dateSpinner, timeSpinner;
    private JButton findRouteBtn;
    private JTextArea resultArea;
    private MapPanel mapPanel;

    private String[] cities = {"Chennai", "Coimbatore", "Madurai", "Trichy", "Salem", "Bangalore", "Hyderabad"};

    public TravelPlanner() {
        setTitle("India Travel Route Planner");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Top Panel (Controls)
        JPanel controlPanel = new JPanel(new GridLayout(3, 2, 10, 10));

        cityFrom = new JComboBox<>(cities);
        cityTo = new JComboBox<>(cities);
        transportBox = new JComboBox<>(new String[]{"Bus", "Train", "Airplane"});

        dateSpinner = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinner, "dd/MM/yyyy");
        dateSpinner.setEditor(dateEditor);

        timeSpinner = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor timeEditor = new JSpinner.DateEditor(timeSpinner, "HH:mm");
        timeSpinner.setEditor(timeEditor);

        findRouteBtn = new JButton("Find Best Route");

        controlPanel.add(new JLabel("From:"));
        controlPanel.add(cityFrom);
        controlPanel.add(new JLabel("To:"));
        controlPanel.add(cityTo);
        controlPanel.add(new JLabel("Mode of Transport:"));
        controlPanel.add(transportBox);

        JPanel dateTimePanel = new JPanel(new GridLayout(1, 4));
        dateTimePanel.add(new JLabel("Date:"));
        dateTimePanel.add(dateSpinner);
        dateTimePanel.add(new JLabel("Time:"));
        dateTimePanel.add(timeSpinner);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(controlPanel, BorderLayout.NORTH);
        topPanel.add(dateTimePanel, BorderLayout.CENTER);
        topPanel.add(findRouteBtn, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);

        // Map Panel with zoom
        mapPanel = new MapPanel();
        add(mapPanel, BorderLayout.CENTER);

        // Zoom Buttons
        JPanel zoomPanel = new JPanel(new FlowLayout());
        JButton zoomInBtn = new JButton("Zoom In");
        JButton zoomOutBtn = new JButton("Zoom Out");
        zoomInBtn.addActionListener(e -> mapPanel.zoomIn());
        zoomOutBtn.addActionListener(e -> mapPanel.zoomOut());
        zoomPanel.add(zoomInBtn);
        zoomPanel.add(zoomOutBtn);
        add(zoomPanel, BorderLayout.EAST);

        // Result
        resultArea = new JTextArea(5, 30);
        resultArea.setEditable(false);
        add(new JScrollPane(resultArea), BorderLayout.SOUTH);

        // Action
        findRouteBtn.addActionListener(e -> showBestRoute());
    }

    private double getDistance(String from, String to) {
        Map<String, Integer> cityIndex = new HashMap<>();
        cityIndex.put("Chennai", 0);
        cityIndex.put("Coimbatore", 1);
        cityIndex.put("Madurai", 2);
        cityIndex.put("Trichy", 3);
        cityIndex.put("Salem", 4);
        cityIndex.put("Bangalore", 5);
        cityIndex.put("Hyderabad", 6);

        double[][] dist = {
            {0, 500, 460, 330, 330, 350, 630},
            {500, 0, 200, 200, 160, 360, 900},
            {460, 200, 0, 130, 250, 430, 1000},
            {330, 200, 130, 0, 140, 310, 900},
            {330, 160, 250, 140, 0, 200, 700},
            {350, 360, 430, 310, 200, 0, 570},
            {630, 900, 1000, 900, 700, 570, 0}
        };

        return dist[cityIndex.get(from)][cityIndex.get(to)];
    }

    private double getBaseDuration(String mode, double dist) {
        if (mode.equals("Bus")) {
            return dist / 60 + 1; // 60 km/h + 1h overhead
        } else if (mode.equals("Train")) {
            return dist / 80 + 0.5; // 80 km/h + 0.5h overhead
        } else { // Airplane
            return dist / 800 + 1.5; // 800 km/h + 1.5h overhead
        }
    }

    private java.util.List<LocalTime> getDepartures(String mode, double dist) {
        java.util.List<LocalTime> deps = new ArrayList<>();
        if (mode.equals("Airplane")) {
            if (dist < 400) return deps; // No flights for short distances
            deps.add(LocalTime.of(7, 0));
            deps.add(LocalTime.of(12, 0));
            deps.add(LocalTime.of(17, 0));
            deps.add(LocalTime.of(21, 0));
        } else if (mode.equals("Train")) {
            deps.add(LocalTime.of(5, 30));
            deps.add(LocalTime.of(9, 0));
            deps.add(LocalTime.of(14, 30));
            deps.add(LocalTime.of(19, 0));
            deps.add(LocalTime.of(23, 0));
        } else { // Bus
            for (int h = 0; h < 24; h++) {
                deps.add(LocalTime.of(h, 0));
                deps.add(LocalTime.of(h, 30));
            }
        }
        Collections.sort(deps);
        return deps;
    }

    private void showBestRoute() {
        String from = (String) cityFrom.getSelectedItem();
        String to = (String) cityTo.getSelectedItem();
        String mode = (String) transportBox.getSelectedItem();

        Date dateValue = (Date) dateSpinner.getValue();
        Date timeValue = (Date) timeSpinner.getValue();

        LocalDate selectedDate = dateValue.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime selectedTime = timeValue.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalDateTime selectedDT = selectedDate.atTime(selectedTime);

        if (from.equals(to)) {
            resultArea.setText("From and To cities are the same. No travel needed.");
            mapPanel.setRoute(null, null, null);
            return;
        }

        double dist = getDistance(from, to);
        java.util.List<LocalTime> deps = getDepartures(mode, dist);

        if (deps.isEmpty()) {
            resultArea.setText("No " + mode + " service available for this route.");
            mapPanel.setRoute(null, null, null);
            return;
        }

        LocalTime nextDep = null;
        boolean nextDay = false;
        for (LocalTime d : deps) {
            if (!d.isBefore(selectedTime)) {
                nextDep = d;
                break;
            }
        }
        if (nextDep == null) {
            nextDep = deps.get(0);
            nextDay = true;
        }

        LocalDateTime depDT = (nextDay ? selectedDate.plusDays(1) : selectedDate).atTime(nextDep);

        double hours = getBaseDuration(mode, dist);
        long baseMinutes = (long) (hours * 60);

        String traffic = "";
        long minutes = baseMinutes;
        if (mode.equals("Bus")) {
            int hour = selectedTime.getHour();
            traffic = (hour >= 7 && hour <= 10 || hour >= 16 && hour <= 19) ? "Heavy" : "Light";
            if (traffic.equals("Heavy")) {
                minutes += (long) (baseMinutes * 0.2); // 20% extra time for heavy traffic
            }
        }

        LocalDateTime arrDT = depDT.plusMinutes(minutes);

        String result = "Best Route from " + from + " to " + to +
                "\nMode: " + mode +
                "\nDeparture: " + depDT.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) +
                "\nArrival: " + arrDT.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) +
                "\nTravel Time: " + (minutes / 60) + " hours " + (minutes % 60) + " minutes" +
                (traffic.isEmpty() ? "" : "\nTraffic: " + traffic);

        resultArea.setText(result);

        // Draw route on map
        mapPanel.setRoute(from, to, traffic);
    }

    // Map Panel with zoom functionality
    class MapPanel extends JPanel {
        private String fromCity, toCity, trafficStatus;
        private Map<String, Point> cityCoords;
        private double zoomLevel = 1.0; // Default zoom level
        private final double ZOOM_INCREMENT = 0.2;
        private final double MIN_ZOOM = 0.5;
        private final double MAX_ZOOM = 2.0;

        public MapPanel() {
            cityCoords = new HashMap<>();
            cityCoords.put("Chennai", new Point(800, 500));
            cityCoords.put("Coimbatore", new Point(200, 600));
            cityCoords.put("Madurai", new Point(400, 650));
            cityCoords.put("Trichy", new Point(500, 600));
            cityCoords.put("Salem", new Point(350, 500));
            cityCoords.put("Bangalore", new Point(300, 350));
            cityCoords.put("Hyderabad", new Point(400, 100));

            // Add mouse wheel listener for zoom
            addMouseWheelListener(new MouseWheelListener() {
                @Override
                public void mouseWheelMoved(MouseWheelEvent e) {
                    int notches = e.getWheelRotation();
                    if (notches < 0) {
                        zoomIn();
                    } else {
                        zoomOut();
                    }
                }
            });
        }

        public void zoomIn() {
            if (zoomLevel < MAX_ZOOM) {
                zoomLevel += ZOOM_INCREMENT;
                repaint();
            }
        }

        public void zoomOut() {
            if (zoomLevel > MIN_ZOOM) {
                zoomLevel -= ZOOM_INCREMENT;
                repaint();
            }
        }

        public void setRoute(String from, String to, String traffic) {
            this.fromCity = from;
            this.toCity = to;
            this.trafficStatus = traffic;
            repaint();
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            // Simple background
            g.setColor(Color.LIGHT_GRAY);
            g.fillRect(0, 0, getWidth(), getHeight());

            // Calculate center of panel
            int centerX = getWidth() / 2;
            int centerY = getHeight() / 2;

            // Draw all cities with scaled coordinates
            g.setColor(Color.BLUE);
            for (Map.Entry<String, Point> entry : cityCoords.entrySet()) {
                Point p = entry.getValue();
                int scaledX = (int) (centerX + (p.x - centerX) * zoomLevel);
                int scaledY = (int) (centerY + (p.y - centerY) * zoomLevel);
                g.fillOval(scaledX - 5, scaledY - 5, 10, 10);
                g.setColor(Color.BLACK);
                g.drawString(entry.getKey(), scaledX - 20, scaledY - 10);
                g.setColor(Color.BLUE);
            }

            if (fromCity != null && toCity != null) {
                Point p1 = cityCoords.get(fromCity);
                Point p2 = cityCoords.get(toCity);
                int scaledX1 = (int) (centerX + (p1.x - centerX) * zoomLevel);
                int scaledY1 = (int) (centerY + (p1.y - centerY) * zoomLevel);
                int scaledX2 = (int) (centerX + (p2.x - centerX) * zoomLevel);
                int scaledY2 = (int) (centerY + (p2.y - centerY) * zoomLevel);

                g.setColor((trafficStatus != null && trafficStatus.equals("Heavy")) ? Color.RED : Color.GREEN);
                g.drawLine(scaledX1, scaledY1, scaledX2, scaledY2);

                // Highlight start and end
                g.setColor(Color.YELLOW);
                g.fillOval(scaledX1 - 5, scaledY1 - 5, 10, 10);
                g.fillOval(scaledX2 - 5, scaledY2 - 5, 10, 10);
            }

            // Display zoom level
            g.setColor(Color.BLACK);
            g.drawString(String.format("Zoom: %.1fx", zoomLevel), 10, 20);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TravelPlanner().setVisible(true));
    }
}
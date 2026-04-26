package universe;

import org.lwjgl.opengl.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import javax.swing.*;

public class MainGL {

    private long window;
    private SolarSystem solarSystem = new SolarSystem();
    
    private Body targetBody = null;
    private double zoom = 150.0;
    private double yaw = 0.0;  
    private double pitch = 20.0; 
    
    private boolean isDragging = false;
    private double lastMouseX = 0;
    private double lastMouseY = 0;

    private int width = 1200, height = 800;
    private int sphereDisplayList; 

    private final double[] allowedSpeeds = {0.0, 0.25, 0.5, 1.0, 2.0, 4.0, 8.0, 16.0, 32.0, 64.0};
    private int speedIndex = 3; 
    private int storedSpeedIndex = 3; 

    private boolean showGravityLines = false;
    private boolean showTrails = false;
    private int renderFrameCounter = 0;

    private int configParticles = 500;
    private double configSpaceSize = 100.0;
    private boolean configCentralStar = true;

    public void run() {
        if (!showSetupDialog()) return; 
        init();
        loop();
        glfwTerminate();
    }

    private boolean showSetupDialog() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) {} 

        JTextField particlesField = new JTextField(String.valueOf(configParticles));
        JTextField spaceSizeField = new JTextField(String.valueOf(configSpaceSize));
        JCheckBox centralStarBox = new JCheckBox("Include Supergiant Star in Center", configCentralStar);

        Object[] message = {
            "Welcome to Galaxy Simulator 3D!\n\n",
            "Number of Random Particles:", particlesField,
            "Size of Spawn Space (Radius):", spaceSizeField,
            " ", 
            centralStarBox
        };

        int option = JOptionPane.showConfirmDialog(null, message, "Simulation Setup", 
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (option == JOptionPane.OK_OPTION) {
            try {
                configParticles = Integer.parseInt(particlesField.getText());
                configSpaceSize = Double.parseDouble(spaceSizeField.getText());
                configCentralStar = centralStarBox.isSelected();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Invalid numbers entered! Using previous settings.", "Error", JOptionPane.ERROR_MESSAGE);
            }
            return true;
        }
        return false; 
    }

    private void init() {
        glfwInit();
        window = glfwCreateWindow(width, height, "Galaxy Simulator 3D", 0, 0);
        glfwMakeContextCurrent(window);
        GL.createCapabilities();

        glEnable(GL_DEPTH_TEST);
        glEnable(GL_LIGHTING);   
        glEnable(GL_LIGHT0);     
        glEnable(GL_COLOR_MATERIAL); 
        glColorMaterial(GL_FRONT_AND_BACK, GL_AMBIENT_AND_DIFFUSE);
        
        float[] ambientLight = {0.7f, 0.7f, 0.7f, 1.0f};
        glLightModelfv(GL_LIGHT_MODEL_AMBIENT, ambientLight);

        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        sphereDisplayList = glGenLists(1);
        glNewList(sphereDisplayList, GL_COMPILE);
        drawSphereGeometry(1.0); 
        glEndList();

        glfwSetScrollCallback(window, (win, xoffset, yoffset) -> {
            zoom -= yoffset * (zoom * 0.1); 
            if (zoom < 2.0) zoom = 2.0;
            updateWindowTitle();     
        });

        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            double[] xpos = new double[1], ypos = new double[1];
            glfwGetCursorPos(window, xpos, ypos);

            if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                targetBody = getClickedBody(xpos[0], ypos[0]);
            } else if (button == GLFW_MOUSE_BUTTON_RIGHT) {
                if (action == GLFW_PRESS) {
                    isDragging = true;
                    lastMouseX = xpos[0];
                    lastMouseY = ypos[0];
                } else if (action == GLFW_RELEASE) {
                    isDragging = false;
                }
            }
        });

        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (action == GLFW_PRESS) {
                if (key == GLFW_KEY_UP) {
                    if (speedIndex < allowedSpeeds.length - 1) speedIndex++;
                    updateWindowTitle();
                } else if (key == GLFW_KEY_DOWN) {
                    if (speedIndex > 0) speedIndex--;
                    updateWindowTitle();
                } else if (key == GLFW_KEY_L) {
                    showGravityLines = !showGravityLines;
                    updateWindowTitle();
                } else if (key == GLFW_KEY_T) {
                    showTrails = !showTrails;
                    updateWindowTitle();
                } else if (key == GLFW_KEY_SPACE) {
                    if (speedIndex == 0) {
                        speedIndex = storedSpeedIndex; 
                    } else {
                        storedSpeedIndex = speedIndex; 
                        speedIndex = 0;                
                    }
                    updateWindowTitle();
                } else if (key == GLFW_KEY_R) {
                    //Trigger Restart Sequence
                    handleRestart();
                }
            }
        });

        glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            if (isDragging) {
                double dx = xpos - lastMouseX;
                double dy = ypos - lastMouseY;
                yaw += dx * 0.4;  
                pitch += dy * 0.4;
                if (pitch > 89.0) pitch = 89.0;
                if (pitch < -89.0) pitch = -89.0;
                lastMouseX = xpos;
                lastMouseY = ypos;
            }
        });

        // Generate the universe for the first time
        generateUniverse();
    }

    // Restart Sequence Logic
    private void handleRestart() {

        int tempSpeed = speedIndex; //Time ko roko
        speedIndex = 0;
        updateWindowTitle();

        
        int choice = JOptionPane.showConfirmDialog(null, 
                "Are you sure you want to clear the simulation and start over?", 
                "Confirm Restart", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            if (showSetupDialog()) {
                generateUniverse();
                return; 
            }
        }
        
        speedIndex = tempSpeed;
        updateWindowTitle();
    }

    //Extracted Universe Generation
    private void generateUniverse() {
        solarSystem.getBodies().clear(); 
        
        targetBody = null;
        zoom = 150.0;
        yaw = 0.0;
        pitch = 20.0;
        speedIndex = 3; 
        renderFrameCounter = 0;

        if (configCentralStar) {
            solarSystem.addBody(new Body(500, 4, new Vector3(0, 0, 0), new Vector3(0, 0, 0)));
        }
        
        for (int i = 0; i < configParticles; i++) { 
            double startRadius = 0.8 + (Math.random() * 0.6); 
            double rx = (Math.random() * 2.0 - 1.0) * configSpaceSize;
            double ry = (Math.random() * 2.0 - 1.0) * configSpaceSize;
            double rz = (Math.random() * 2.0 - 1.0) * configSpaceSize;
            
            solarSystem.addBody(new Body(startRadius * 2, startRadius,
                new Vector3(rx, ry, rz),
                new Vector3(Math.random()-0.5, Math.random()-0.5, Math.random()-0.5)
            ));
        }
        
        updateWindowTitle(); 
    }

    private void updateWindowTitle() {
        double currentSpeed = allowedSpeeds[speedIndex];
        String status = (currentSpeed == 0.0) ? "PAUSED" : currentSpeed + "x";
        String lines = showGravityLines ? " | Web: ON (L)" : " | Web: OFF (L)";
        String trailsStatus = showTrails ? " | Trails: ON (T)" : " | Trails: OFF (T)";
        
        double zoomMultiplier = 150.0 / zoom;
        String zoomStr = String.format(" | Zoom: %.1fx", zoomMultiplier);
        
        // Added the Restart control to the display
        glfwSetWindowTitle(window, "Galaxy Sim 3D - Time: " + status + lines + trailsStatus + zoomStr + " | Restart (R)");
    }

    private void loop() {
        while (!glfwWindowShouldClose(window)) {
            
            double currentSpeed = allowedSpeeds[speedIndex];
            
            if (currentSpeed > 0.0) {
                if (currentSpeed < 1.0) {
                    solarSystem.update(0.02 * currentSpeed);
                } else {
                    int physicsLoops = (int) currentSpeed;
                    for (int i = 0; i < physicsLoops; i++) {
                        solarSystem.update(0.02);
                    }
                }
            }

            if (currentSpeed > 0.0 && renderFrameCounter % 3 == 0) {
                for (Body b : solarSystem.getBodies()) {
                    b.recordTrail();
                }
            }
            renderFrameCounter++;
            
            if (targetBody != null && !solarSystem.getBodies().contains(targetBody)) {
                targetBody = null; 
            }

            int[] w = new int[1], h = new int[1];
            glfwGetWindowSize(window, w, h);
            if (w[0] > 0 && h[0] > 0) {
                width = w[0]; height = h[0];
                glViewport(0, 0, width, height);
                glMatrixMode(GL_PROJECTION);
                glLoadIdentity();
                double aspect = (double) width / height;
                double fH = Math.tan(Math.toRadians(60.0) / 2.0) * 1.0; 
                double fW = fH * aspect;
                glFrustum(-fW, fW, -fH, fH, 1.0, 5000.0); 
                glMatrixMode(GL_MODELVIEW);
            }

            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
            glLoadIdentity();

            glTranslated(0, 0, -zoom);      
            glRotated(pitch, 1, 0, 0);      
            glRotated(yaw, 0, 1, 0);        
            
            if (targetBody != null) {
                glTranslated(-targetBody.position.x, -targetBody.position.y, -targetBody.position.z);
            }

            float[] lightPos = {0.0f, 0.0f, 0.0f, 1.0f}; 
            glLightfv(GL_LIGHT0, GL_POSITION, lightPos);

            if (showGravityLines && !solarSystem.getBodies().isEmpty()) {
                Body biggest = solarSystem.getBodies().get(0);
                for (Body b : solarSystem.getBodies()) {
                    if (b.mass > biggest.mass) biggest = b;
                }

                glDisable(GL_LIGHTING); 
                glEnable(GL_BLEND);     
                
                glBegin(GL_LINES);
                glColor4d(0.2, 0.5, 1.0, 0.2); 

                for (Body b : solarSystem.getBodies()) {
                    if (b == biggest) continue;
                    glVertex3d(biggest.position.x, biggest.position.y, biggest.position.z);
                    glVertex3d(b.position.x, b.position.y, b.position.z);
                }
                
                glEnd();
                glDisable(GL_BLEND);
                glEnable(GL_LIGHTING);
            }

            if (showTrails) {
                glDisable(GL_LIGHTING); 
                glEnable(GL_BLEND);

                for (Body b : solarSystem.getBodies()) {
                    if (b.trailCount < 2) continue; 

                    applyStarColor(b, 0.4); 

                    glBegin(GL_LINE_STRIP);
                    
                    for (int i = 0; i < b.trailCount; i++) {
                        int index = (b.trailHead - b.trailCount + i + Body.MAX_TRAIL) % Body.MAX_TRAIL;
                        glVertex3d(b.trail[index].x, b.trail[index].y, b.trail[index].z);
                    }
                    glVertex3d(b.position.x, b.position.y, b.position.z);
                    
                    glEnd();
                }

                glDisable(GL_BLEND);
                glEnable(GL_LIGHTING);
            }

            for (Body b : solarSystem.getBodies()) {
                glPushMatrix();
                glTranslated(b.position.x, b.position.y, b.position.z);
                glScaled(b.radius, b.radius, b.radius);
                
                applyStarColor(b, 1.0); 
                
                glCallList(sphereDisplayList); 
                glPopMatrix();
            }

            glfwSwapBuffers(window);
            glfwPollEvents();
        }
    }

    private void applyStarColor(Body b, double alpha) {
        if (b == targetBody) {
            glColor4d(0.0, 1.0, 0.0, alpha); 
            return;
        }

        double t = (b.radius - 1.0) / 1.8;  
        if (t < 0) t = 0.0;
        if (t > 1) t = 1.0;

        double red = 0, green = 0, blue = 0;

        if (t < 0.33) {
            double p = t / 0.33; 
            red   = 0.4 + (0.6 * p);
            green = 0.7 - (0.4 * p);
            blue  = 1.0 - (0.5 * p);
        } else if (t < 0.66) {
            double p = (t - 0.33) / 0.33;
            red   = 1.0;
            green = 0.3 + (0.7 * p);
            blue  = 0.5 - (0.3 * p);
        } else {
            double p = (t - 0.66) / 0.34;
            red   = 1.0;
            green = 1.0;
            blue  = 0.2 + (0.8 * p);
        }

        glColor4d(red, green, blue, alpha);
    }

    private Body getClickedBody(double mouseX, double mouseY) {
        double ndcX = (2.0 * mouseX) / width - 1.0;
        double ndcY = 1.0 - (2.0 * mouseY) / height;

        double fH = Math.tan(Math.toRadians(60.0) / 2.0) * 1.0;
        double fW = fH * ((double) width / height);

        Vector3 rayDir = new Vector3(ndcX * fW, ndcY * fH, -1.0).normalize();

        double radPitch = Math.toRadians(-pitch); 
        double radYaw = Math.toRadians(-yaw);

        double cosP = Math.cos(radPitch), sinP = Math.sin(radPitch);
        double dirY = rayDir.y * cosP - rayDir.z * sinP;
        double dirZ = rayDir.y * sinP + rayDir.z * cosP;
        rayDir.y = dirY; rayDir.z = dirZ;

        double cosY = Math.cos(radYaw), sinY = Math.sin(radYaw);
        double dirX = rayDir.x * cosY + rayDir.z * sinY;
        dirZ = -rayDir.x * sinY + rayDir.z * cosY;
        rayDir.x = dirX; rayDir.z = dirZ;

        Vector3 camOffset = new Vector3(0, 0, zoom);
        
        double oy = camOffset.y * cosP - camOffset.z * sinP;
        double oz = camOffset.y * sinP + camOffset.z * cosP;
        camOffset.y = oy; camOffset.z = oz;

        double ox = camOffset.x * cosY + camOffset.z * sinY;
        oz = -camOffset.x * sinY + camOffset.z * cosY;
        camOffset.x = ox; camOffset.z = oz;

        double targetX = targetBody != null ? targetBody.position.x : 0;
        double targetY = targetBody != null ? targetBody.position.y : 0;
        double targetZ = targetBody != null ? targetBody.position.z : 0;
        
        Vector3 rayOrigin = new Vector3(targetX + camOffset.x, targetY + camOffset.y, targetZ + camOffset.z);

        Body closest = null;
        double minDist = Double.MAX_VALUE;

        for (Body b : solarSystem.getBodies()) {
            Vector3 oc = rayOrigin.subtract(b.position);
            double a = rayDir.dot(rayDir); 
            double b_coeff = 2.0 * oc.dot(rayDir);
            double clickRadius = b.radius * 3.0; 
            double c = oc.dot(oc) - (clickRadius * clickRadius);

            double discriminant = b_coeff * b_coeff - 4 * a * c;
            
            if (discriminant > 0) {
                double t = (-b_coeff - Math.sqrt(discriminant)) / (2.0 * a); 
                if (t > 0 && t < minDist) {
                    minDist = t;
                    closest = b;
                }
            }
        }
        return closest;
    }

    private void drawSphereGeometry(double r) {
        int slices = 16, stacks = 16; 
        //The Spherical to Cartesian Conversion kyoki ye mujhai pata nhi
        for (int i = 0; i < stacks; i++) {
            double lat0 = Math.PI * (-0.5 + (double) i / stacks);
            double lat1 = Math.PI * (-0.5 + (double) (i + 1) / stacks);
            
            glBegin(GL_TRIANGLE_STRIP);
            for (int j = 0; j <= slices; j++) {
                double lng = 2 * Math.PI * j / slices;
                
                double nx0 = Math.cos(lat0) * Math.cos(lng);
                double ny0 = Math.sin(lat0);
                double nz0 = Math.cos(lat0) * Math.sin(lng);
                
                double nx1 = Math.cos(lat1) * Math.cos(lng);
                double ny1 = Math.sin(lat1);
                double nz1 = Math.cos(lat1) * Math.sin(lng);

                glNormal3d(nx0, ny0, nz0);
                glVertex3d(r * nx0, r * ny0, r * nz0);
                
                glNormal3d(nx1, ny1, nz1);
                glVertex3d(r * nx1, r * ny1, r * nz1);
            }
            glEnd();
        }
    }

    public static void main(String[] args) { new MainGL().run(); }
}
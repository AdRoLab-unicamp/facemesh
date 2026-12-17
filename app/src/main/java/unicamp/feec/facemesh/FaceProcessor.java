package unicamp.feec.facemesh;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Point;
import android.util.Log;
import android.widget.Button;
import com.google.mediapipe.formats.proto.LandmarkProto;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Date;

public class FaceProcessor {

    private static int screenWidth = 0;
    private static int screenHeight = 0;

    private static final String TAG = "FaceProcessor";

    private static int uLipTop[] = {61,185,40,39,37,0,267,269,270,409,291};
    private static int lLipBottom[] = {61,146,91,181,84,17,314,405,321,375,291};
    private static int lLipTop[] = {78,95,88,178,87,14,317,402,318,324,308};
    private static int uLipBottom[] = {78,191,80,81,82,13,312,311,310,415,308};

    private static int NDISTS = 27;
    private static float dists[] = new float[NDISTS];
    private static int ndists = 0;
    private static int state = 0;
    private static int lastState = 0;
    private static String expressions[] = {"NEUTRAL", "HALF SMILING", "FULL SMILING", "KISSING", "MOUTH OPEN"};
    private static float CONFIDENCE[] = {0.97f, 0.97f, 0.97f, 0.97f, 0.97f};
    private static int nexpressions = expressions.length;
    private static int expression = -1;
    private static Date startDate = null;
    private static Date currDate = null;
    private static int frameCount = 0;
    private static int WAITEXPR = 100;
    private static int NTRAININGPOINTS = 75;
    private static String message;
    private static FileWriter fwriter = null;
    private static Classifier classifier = null;
    private static int nDetections[] = {0, 0, 0, 0, 0};
    private static boolean startedOn = false;
    private static boolean isMoving = false;
    private static boolean isTurning = false;
    private static boolean reverseOn = false;
    private static boolean reverseChanged = false;
    private static int lastAction = -1;
    private static int exprThr = 6;
    private static Button saveButton = null;
    private static Button forwardButton = null;
    private static Button leftButton = null;
    private static Button rightButton = null;
    private static RobotControl robotControl = null;

    protected static final GlobalData singleton = GlobalData.getInstance();

    public FaceProcessor() {
        Point size = singleton.getScreenSize();
        screenWidth = size.x;
        screenHeight = (int)(size.y * 0.70);
        saveButton = singleton.getSaveButton();
        forwardButton = singleton.getForwardButton();
        leftButton = singleton.getLeftButton();
        rightButton = singleton.getRightButton();
        robotControl = singleton.getRobotControl();
    }

    // process a landmark
    public void process(LandmarkProto.NormalizedLandmarkList landmarks) {

        // compute scale
        LandmarkProto.NormalizedLandmark lEyeTop = landmarks.getLandmark(396);
        LandmarkProto.NormalizedLandmark lEyeBottom = landmarks.getLandmark(374);
        LandmarkProto.NormalizedLandmark rEyeTop = landmarks.getLandmark(159);
        LandmarkProto.NormalizedLandmark rEyeBottom = landmarks.getLandmark(145);
        double xl = ((lEyeTop.getX() + lEyeBottom.getX()) / 2) * screenWidth;
        double yl = ((lEyeTop.getY() + lEyeBottom.getY()) / 2) * screenHeight;
        double xr = ((rEyeTop.getX() + rEyeBottom.getX()) / 2) * screenWidth;
        double yr = ((rEyeTop.getY() + rEyeBottom.getY()) / 2) * screenHeight;
        double scale = Math.sqrt((xl - xr) * (xl - xr) + (yl - yr) * (yl - yr));

        // compute distances
        LandmarkProto.NormalizedLandmark lLeft;
        LandmarkProto.NormalizedLandmark lRight;
        LandmarkProto.NormalizedLandmark lTop;
        LandmarkProto.NormalizedLandmark lBottom;

        ndists = 0;

        // horizontal upper lip top
        for (int i = 0; i < 5; i++) {
            lLeft = landmarks.getLandmark(uLipTop[i]);
            lRight = landmarks.getLandmark(uLipTop[10 - i]);
            xl = lLeft.getX() * screenWidth;
            yl = lLeft.getY() * screenHeight;
            xr = lRight.getX() * screenWidth;
            yr = lRight.getY() * screenHeight;
            dists[ndists] = (float) (Math.sqrt((xl - xr) * (xl - xr) + (yl - yr) * (yl - yr)) / scale);
            ndists++;
        }

        // horizontal upper lib bottom
        for (int i = 0; i < 4; i++) {
            lLeft = landmarks.getLandmark(lLipBottom[i + 1]);
            lRight = landmarks.getLandmark(lLipBottom[9 - i]);
            xl = lLeft.getX() * screenWidth;
            yl = lLeft.getY() * screenHeight;
            xr = lRight.getX() * screenWidth;
            yr = lRight.getY() * screenHeight;
            dists[ndists] = (float) (Math.sqrt((xl - xr) * (xl - xr) + (yl - yr) * (yl - yr)) / scale);
            ndists++;
        }

        // vertical upper lib
        for (int i = 1; i < 10; i++) {
            lTop = landmarks.getLandmark(uLipTop[i]);
            lBottom = landmarks.getLandmark(lLipBottom[i]);
            xl = lTop.getX() * screenWidth;
            yl = lTop.getY() * screenHeight;
            xr = lBottom.getX() * screenWidth;
            yr = lBottom.getY() * screenHeight;
            dists[ndists] = (float) (Math.sqrt((xl - xr) * (xl - xr) + (yl - yr) * (yl - yr)) / scale);
            ndists++;
        }

        // vertical lower lib
        for (int i = 1; i < 10; i++) {
            lBottom = landmarks.getLandmark(uLipBottom[i]);
            lTop = landmarks.getLandmark(lLipTop[i]);
            xl = lTop.getX() * screenWidth;
            yl = lTop.getY() * screenHeight;
            xr = lBottom.getX() * screenWidth;
            yr = lBottom.getY() * screenHeight;
            dists[ndists] = (float) (Math.sqrt((xl - xr) * (xl - xr) + (yl - yr) * (yl - yr)) / scale);
            ndists++;
        }

        // get state
        state = singleton.getState();
        if (state == 1 && lastState != 1) {   // training started
            lastState = 1;
            expression = 0;
            startDate = new Date();
            frameCount = 0;
            message = "STAY " + expressions[0];
            singleton.setMessage(message);
            // open point files
            Context ctx = singleton.getContext();
            File file = new File(ctx.getExternalFilesDir(null), "points.csv");
            try {
                if (fwriter != null) fwriter.close();
                fwriter = new FileWriter(file);
            } catch (IOException e) {
                Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            }

            return;
        }

        if (state == 1) {    // training in progress
            if (frameCount == NTRAININGPOINTS) {  // change expression
                expression++;
                frameCount = 0;
                if (expression == nexpressions) {  // done
                    singleton.setState(0);   // done
                    lastState = 0;
                    singleton.setMessage("DONE.");
                    saveButton.setBackgroundColor(Color.GREEN);
                    // close points file
                    try {
                        if (fwriter != null) fwriter.close();
                    } catch(Exception e) {
                        Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
                    }
                    return;
                }
                if(expression != (nexpressions - 1)) message = "STAY " + expressions[expression];
                else message = "STAY WITH " + expressions[expression];
                singleton.setMessage(message);
                frameCount = 0;
            }
            // check elapsed time from last point
            currDate = new Date();
            if ((currDate.getTime() - startDate.getTime()) < WAITEXPR) return;

            // time to get point
            frameCount++;
            startDate = new Date();
            if(frameCount >= NTRAININGPOINTS/3) {
                // write points to file
                try {
                    String str = "";
                    for (int i = 0; i < NDISTS; i++) {
                        str = String.valueOf(dists[i]);
                        if(str.length() > 6) str = str.substring(0, 6);
                        fwriter.write(str, 0, str.length());
                        fwriter.write(",", 0, 1);
                    }
                    for (int i = 0; i < nexpressions; i++) {
                        if(i == expression) str = String.valueOf(1);
                        else  str = String.valueOf(0);
                        fwriter.write(str, 0, str.length());
                        if (i < nexpressions - 1) fwriter.write(",", 0, 1);
                        else fwriter.write("\n", 0, 1);
                    }
                    fwriter.flush();
                    Thread.sleep(200);
                } catch (Exception e) {
                    Log.e(TAG, "==== Exception: " + e.toString());
                }
            }
            return;
        }

        // state 2: get expressions
        if(state == 2 && lastState != 2) {
            // create classifier
            // classify MOUTH expression
            if (classifier == null) {
                try {
                    classifier = new Classifier();
                } catch (Exception e) {
                    singleton.setMessage("CLASSIFIER CREATION FAILED");
                    Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
                    classifier = null;
                    return;
                }
            }
            lastState = 2;
        }

        if(state == 2 && classifier != null) {
            // detect expressions
            float maxProbab = -1;
            int maxIndex = 0;
            float[] result = classifier.getResult(dists);
            for (int i = 0; i < result.length; i++) {
                if (result[i] > maxProbab) {
                    maxIndex = i;
                    maxProbab = result[i];
                }
            }
            if (maxProbab > CONFIDENCE[maxIndex]) {
                message = expressions[maxIndex];
                singleton.setMessage(message);
                nDetections[maxIndex]++;
            } else {   // expression not decided
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
            }

            // extract commands
            // neutral
            if (nDetections[0] > exprThr / 2) {
                if (isMoving && isTurning) {   // stop path correction
                    leftButton.setBackgroundColor(Color.WHITE);
                    rightButton.setBackgroundColor(Color.WHITE);
                    isTurning = false;
                    if (reverseOn) robotControl.processCommand(2);
                    else robotControl.processCommand(1);
                }
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
                lastAction = -1;
                reverseChanged = false;
            }
            // II. Mouth open
            // stop moving
            if (nDetections[4] > exprThr / 2 && (isMoving || isTurning)) {
                isMoving = false;
                isTurning = false;
                lastAction = 4;
                forwardButton.setBackgroundColor(Color.WHITE);
                leftButton.setBackgroundColor(Color.WHITE);
                rightButton.setBackgroundColor(Color.WHITE);
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
                robotControl.processCommand(0);
            }
            // long mouth -- reverse
            if (nDetections[4] > 5 * exprThr && !reverseChanged) {
                if (startedOn) reverseOn = !reverseOn;
                if (reverseOn) {
                    forwardButton.setBackgroundColor(Color.YELLOW);
                    forwardButton.setText("B");
                } else {
                    forwardButton.setBackgroundColor(Color.WHITE);
                    forwardButton.setText("F");
                }
                reverseChanged = true;
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
            }
            // very long mouth -- ON/OFF
            if (nDetections[4] > 5 * exprThr) {
                startedOn = !startedOn;
                isMoving = false;
                isTurning = false;
                reverseOn = false;
                reverseChanged = false;
                lastAction = 4;
                if (startedOn) {
                    if (robotControl.isConnected()) {
                        singleton.setMsgColor(Color.GREEN);
                        singleton.setStatus("INTERFACE ON");
                        singleton.setInterfaceOn(true);
                    } else {
                        robotControl.connect();
                        if (robotControl.isConnected()) {
                            singleton.setMsgColor(Color.GREEN);
                            singleton.setStatus("INTERFACE ON");
                            singleton.setInterfaceOn(true);
                        } else {
                            singleton.setMsgColor(Color.BLACK);
                            singleton.setStatus("DISCONNECTED");
                            singleton.setInterfaceOn(false);
                        }
                    }
                } else {
                    singleton.setMsgColor(Color.RED);
                    singleton.setStatus("INTERFACE OFF");
                    singleton.setInterfaceOn(false);
                }
                forwardButton.setBackgroundColor(Color.WHITE);
                forwardButton.setText("F");
                leftButton.setBackgroundColor(Color.WHITE);
                rightButton.setBackgroundColor(Color.WHITE);
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
            }

            // Kiss -- move front
            if (nDetections[3] > 2*exprThr && !isMoving) {
                forwardButton.setBackgroundColor(Color.RED);
                leftButton.setBackgroundColor(Color.WHITE);
                rightButton.setBackgroundColor(Color.WHITE);
                isMoving = true;
                isTurning = false;
                lastAction = 3;
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
                if(reverseOn) robotControl.processCommand(2);
                else robotControl.processCommand(1);
            }
            // Half Smile -- move left
            if (nDetections[1] > exprThr && lastAction != 0) {
                isTurning = true;
                lastAction = 1;
                rightButton.setBackgroundColor(Color.RED);
                leftButton.setBackgroundColor(Color.WHITE);
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
                if(isMoving) {
                    if (reverseOn) robotControl.processCommand(7);
                    else robotControl.processCommand(5);
                } else robotControl.processCommand(3);
            }
            // Full Smile -- move right
            if (nDetections[2] > exprThr && lastAction != 1) {
                isTurning = true;
                lastAction = 2;
                leftButton.setBackgroundColor(Color.RED);
                rightButton.setBackgroundColor(Color.WHITE);
                for (int i = 0; i < nexpressions; i++) nDetections[i] = 0;
                if(isMoving) {
                    if (reverseOn) robotControl.processCommand(8);
                    else robotControl.processCommand(6);
                } else robotControl.processCommand(4);
            }
        }

    }
}

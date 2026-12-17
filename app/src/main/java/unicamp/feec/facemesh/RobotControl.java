package unicamp.feec.facemesh;

import android.content.Context;
import android.graphics.Color;
import android.media.ToneGenerator;
import android.util.Log;

import org.json.JSONObject;

import java.io.FileInputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class RobotControl {

    private static int lastCommand = -1;
    private static double Vlin = 0;
    private static double Wrot = 0;
    private static double Vleft = 0;
    private static double Vright = 0;
    private static double deltaV = 0;
    private static double wheelAxis = 0;
    private static int respcode = 0;
    private static boolean isConn = false;
    private static String host = "";

    protected static final GlobalData singleton = GlobalData.getInstance();

    private static final String TAG = "RobotControl";


    public RobotControl() {
        Context ctx = singleton.getContext();
        Vlin = singleton.getVlin();
        Wrot = singleton.getWrot();
        Wrot = Wrot * Math.PI / 180;
    }

    public boolean connect() {
        try {
            host = singleton.getRobot();
            HttpFrontEnd http = new HttpFrontEnd(host, "GET", "/motion/maxvels", null);
            http.start();
            int count = 0;
            while (!http.getDone() && count++ < 150) Thread.sleep(20);
            if (count == 150) return false;
            if (http.getRetcode() == 200) {
                JSONObject jobj = http.getJson().getJSONObject("maxvels");
                Vlin = jobj.getDouble("linvel");
                Wrot = jobj.getDouble("rotvel");
                Wrot = Wrot * Math.PI / 180;    // rad/s
                wheelAxis = jobj.getDouble("wheelaxis");
                singleton.setVlin(Vlin);
                singleton.setWrot(Wrot);
                singleton.setWheelAxis(wheelAxis);
                isConn = true;
                return true;
            } else {
                isConn = false;
                return false;
            }
        } catch (Exception e) {
            Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            isConn = false;
            return false;
        }
    }

    public boolean isConnected() {
        return isConn;
    }

    public void disconnect() {
        isConn = false;
        singleton.setStatus("OFFLINE");
    }

    /**
     * Send a command to the robot
     */
    public boolean processCommand(int com) {
        if (isConn == false) return false;
        if (com == lastCommand) return true;
        if (! singleton.getInterfaceOn()) return false;
        Vlin = singleton.getVlin();
        Wrot = singleton.getWrot();
        deltaV = Wrot * wheelAxis / 2;
        switch (com) {
            case 0:      // stop
                Vleft = 0;
                Vright = 0;
                break;
            case 1:     // front
                Vleft = Vlin;
                Vright = Vlin;
                break;
            case 2:     // reverse
                Vleft = -Vlin * 0.5;
                Vright = -Vlin * 0.5;
                break;
            case 3:     // left
                Vleft = -deltaV;
                Vright = deltaV;
                break;
            case 4:     // right
                Vleft = deltaV;
                Vright = -deltaV;
                break;
            case 5:     // front + left
                Vleft = Vlin - deltaV / 2;
                Vright = Vlin + deltaV / 2;
                break;
            case 6:     // front + right
                Vleft = Vlin + deltaV / 2;
                Vright = Vlin - deltaV / 2;
                break;
            case 7:     // reverse + left
                Vleft = -0.5*(Vlin + deltaV / 2);
                Vright = -0.5*(Vlin - deltaV / 2);
                break;
            case 8:     // reverse + right
                Vleft = -0.5*(Vlin - deltaV / 2);
                Vright = -0.5*(Vlin + deltaV / 2);
                break;
        }

        // send command
        try {
            String command = "/motion/vel2/" + Math.round(Vleft) + "/" + Math.round(Vright);
            if (Math.abs(Vleft) < 0.01 && Math.abs(Vright) < 0.01) command = "/motion/stop";
            HttpFrontEnd http = new HttpFrontEnd(host, "PUT", command, null);
            http.start();
            int count = 0;
            while (!http.getDone() && count++ < 10) Thread.sleep(200);
            if(count == 10) return false;
            respcode = http.getRetcode();
            if (respcode == 200) {
                lastCommand = com;
                return true;
            }
            return false;
        } catch (Exception e) {
            Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            lastCommand = -1;
            return false;
        }
    }
}
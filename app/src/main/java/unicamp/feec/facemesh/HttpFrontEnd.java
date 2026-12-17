package unicamp.feec.facemesh;

import android.util.Log;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class HttpFrontEnd extends Thread {

    String robotURL = "";
    int retcode;
    String method;
    String resource;
    JSONObject payload;
    JSONObject json = new JSONObject();
    boolean done = false;


    private static final String TAG = "HttpFrontEnd";

    public HttpFrontEnd(String robot, String met, String res, JSONObject payl) {
        robotURL = robot;
        method = met;
        resource = res;
        payload = payl;
    }

    public void setRobot(String robot) {
        robotURL = robot;
    }
    public JSONObject getJson() {
        return json;
    }
    public int getRetcode() {
        return retcode;
    }
    public boolean getDone () {
        return done;
    }

    public void run() {
        if(robotURL.startsWith("none") || robotURL.startsWith("None")) {   // training only: simulate success
            retcode = 200;
            done = true;
            return;
        }
        try {
            URL url = new URL(robotURL + resource);
            HttpURLConnection httpCon = (HttpURLConnection) url.openConnection();
            httpCon.setConnectTimeout(2000);
            if (payload != null)
                httpCon.setRequestProperty("Content-Type", "application/json");
            if(method != "GET") httpCon.setDoOutput(true);
            httpCon.setDoInput(true);
            httpCon.setRequestMethod(method);
            httpCon.connect();
            if (payload != null)
                httpCon.getOutputStream().write(payload.toString().getBytes());
            InputStream is = (InputStream) httpCon.getContent();
            retcode = httpCon.getResponseCode();
            if (method == "GET" && retcode == 200 && httpCon.getContentType() != null &&
                    httpCon.getContentType().indexOf("/json") >= 0) {
                String line;
                BufferedReader r = new BufferedReader(new InputStreamReader(is));
                StringBuilder total = new StringBuilder();
                for (line = ""; (line = r.readLine()) != null; ) {
                    total.append(line).append('\n');
                }
                // Log.v(TAG, "===== Retdata: " + total.toString());
                json = new JSONObject(total.toString());
            }
            httpCon.disconnect();
            done = true;
        } catch (Exception e) { // json exception
            Log.v(TAG, "Exception: " + e.toString() + " (Retcode: " + retcode + ")");
            done = true;
        }
    }
}


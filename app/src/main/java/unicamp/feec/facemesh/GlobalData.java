package unicamp.feec.facemesh;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Point;
import android.widget.Button;
import android.widget.EditText;

public class GlobalData  {
    private static GlobalData inst = null;
    private static int state = 0;
    private Context context = null;
    private String androidID = null;
    private String robot = null;
    private double Vlin = 0;
    private double Wrot = 0;
    private double wheelAxis = 0;
    private RobotControl robotControl = null;
    private String message = "";
    private String status = "";
    private Point screenSize = null;
    private Button saveButton = null;
    private Button forwardButton = null;
    private Button leftButton = null;
    private Button rightButton = null;
    private int msgColor = Color.BLACK;
    private boolean interfaceOn = false;

    public GlobalData() {
    }

    // the singleton
    public synchronized static GlobalData getInstance() {
        if (inst == null) inst = new GlobalData();
        return inst;
    }

    public int getState() { return state; }
    public void setState(int s) { state = s; }

    public void setContext(Context ctx) { context = ctx; }
    public Context getContext() { return context; }

    public String getAndroidID() { return androidID; }
    public void setAndroidID(String s) { androidID = s; }

    public String getMessage() { return message; }
    public void setMessage(String m) { message = m; }

    public String getStatus() { return status; }
    public void setStatus(String s) { status = s; }

    public Point getScreenSize() { return screenSize; }
    public void setScreenSize(Point p) { screenSize = p; }

    public Button getSaveButton() { return saveButton; }
    public void setSaveButton(Button b) { saveButton = b; }

    public Button getForwardButton() { return forwardButton; }
    public void setForwardButton(Button b) { forwardButton = b; }

    public Button getLeftButton() { return leftButton; }
    public void setLeftButton(Button b) { leftButton = b; }

    public Button getRightButton() { return rightButton; }
    public void setRightButton(Button b) { rightButton = b; }

    public double getVlin() { return Vlin; }
    public void setVlin(double d) { Vlin = d; }

    public double getWrot() { return Wrot; }
    public void setWrot(double d) { Wrot = d; }

    public String getRobot() { return robot; }
    public void setRobot(String r) { robot = r; }

    public double getWheelAxis() { return wheelAxis; }
    public void setWheelAxis(double d) { wheelAxis = d; }

    public RobotControl getRobotControl() { return robotControl; }
    public void setRobotControl(RobotControl r) { robotControl = r; }

    public int getMsgColor() { return msgColor; }
    public void setMsgColor(int c) { msgColor = c; }

    public boolean getInterfaceOn() { return interfaceOn; }
    public void setInterfaceOn(boolean b) { interfaceOn = b; }
}


package unicamp.feec.facemesh;

// Copyright 2019 The MediaPipe Authors.
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.


// bazel build -c opt --strip=ALWAYS     --host_crosstool_top=@bazel_tools//tools/cpp:toolchain     --fat_apk_cpu=arm64-v8a,armeabi-v7a     //mediapipe/examples/android/src/java/com/google/mediapipe/apps/aar_example:mediapipe_face_mesh.aar
// sudo cp bazel-bin/mediapipe/examples/android/src/java/com/google/mediapipe/apps/aar_example/mediapipe_face_mesh.aar ~eleri/mediapipe/facemesh/app/libs

// Edited: mediapipe/graphs/face_mesh/subgraphs/face_renderer_gpu.pbtxt - commented lines 93 and 94

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.ContextMenu;
import android.view.MenuInflater;
import android.view.View;
import android.widget.Button;
import android.provider.Settings.System;
import android.widget.EditText;
import android.widget.TextView;
import android.view.Menu;
import android.view.MenuItem;

import com.google.mediapipe.formats.proto.LandmarkProto.NormalizedLandmarkList;
import com.google.mediapipe.framework.AndroidPacketCreator;
import com.google.mediapipe.framework.Packet;
import com.google.mediapipe.framework.PacketGetter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Main activity of MediaPipe face mesh app. */
public class MainActivity extends BasicActivity {
    private static final String TAG = "MainActivity";

    private static final String INPUT_NUM_FACES_SIDE_PACKET_NAME = "num_faces";
    private static final String OUTPUT_LANDMARKS_STREAM_NAME = "multi_face_landmarks";
    // Max number of faces to detect/process.
    private static final int NUM_FACES = 1;

    private static FaceProcessor faceProcessor = null;
    private static int state = 0;
    private static String message;
    private static String message2;
    private static int respcode;
    private static boolean threadFinished;
    private static EditText urlText;
    private static EditText linvel;
    private static EditText rotvel;
    private static RobotControl robotControl = null;

    protected static final GlobalData singleton = GlobalData.getInstance();


    public FileInputStream createInputStream(String file) {
        try {
            File f = new File(getExternalFilesDir(null), file);
            return new FileInputStream(f);
        } catch (Exception e) {
            Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            return null;
        }
    }

    public FileOutputStream createOutputStream(String file) {
        try {
            File f = new File(getExternalFilesDir(null), file);
            return new FileOutputStream(f);
        } catch (Exception e) {
            Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            return null;
        }
    }

    long getFileLength(String file) {
        try {
            File f = new File(getExternalFilesDir(null), file);
            return f.length();
        } catch (Exception e) {
            Log.d(TAG, String.format("==== EXCEPTION:" + e.getMessage()));
            return 0;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final TextView msgView = (TextView) findViewById(R.id.textview);
        final TextView msgView2 = (TextView) findViewById(R.id.textview2);
        final Button trainButton = (Button) findViewById(R.id.train);
        final Button saveButton = (Button) findViewById(R.id.save);
        final Button loadButton = (Button) findViewById(R.id.load);
        final Button forwardButton = (Button) findViewById(R.id.forward);
        final Button leftButton = (Button) findViewById(R.id.left);
        final Button rightButton = (Button) findViewById(R.id.right);

        msgView.setTypeface(null, Typeface.BOLD);
        msgView2.setTypeface(null, Typeface.BOLD);

        Point screenSize = new Point();
        this.getWindowManager().getDefaultDisplay().getSize(screenSize);
        final String androidID = System.getString(this.getContentResolver(), Settings.Secure.ANDROID_ID);
        singleton.setAndroidID(androidID);
        singleton.setContext(getApplicationContext());
        singleton.setScreenSize(screenSize);
        singleton.setSaveButton(saveButton);
        singleton.setForwardButton(forwardButton);
        singleton.setLeftButton(leftButton);
        singleton.setRightButton(rightButton);

        // set vels from strings
        double Vlin = Double.parseDouble(getResources().getString(R.string.vlin));
        double Wrot = Double.parseDouble(getResources().getString(R.string.wrot));
        Wrot = Wrot*Math.PI/180;
        double wheelAxis = Double.parseDouble(getResources().getString(R.string.wheelaxis));
        final String host = getResources().getString(R.string.robot);
        singleton.setRobot(host);

        // now try to get from robot
        robotControl = new RobotControl();
        robotControl.connect();
        if (robotControl.isConnected()) {
            Vlin = singleton.getVlin();
            Wrot = singleton.getWrot();
            singleton.setStatus("CONNECTED");
        } else {
            singleton.setVlin(Vlin);
            singleton.setWrot(Wrot);
            singleton.setWheelAxis(wheelAxis);
            singleton.setStatus("OFFLINE");
        }
        singleton.setRobotControl(robotControl);

        try {
            File file = new File(getExternalFilesDir(null),
                    singleton.getAndroidID() + ".tflite");
            if (file.exists() && file.length() > 0) {
                loadButton.setBackgroundColor(Color.RED);
                singleton.setState(2);
            } else loadButton.setBackgroundColor(Color.GREEN);

        } catch(Exception e) {}

        FaceProcessor faceProcessor = new FaceProcessor();

        // train buttom callback
        trainButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View arg0) {
                trainButton.setBackgroundColor(Color.RED);
                singleton.setState(1);
                // remove points file
                try {
                    File file = new File(getExternalFilesDir(null),
                            "points.csv");
                    if (file.exists()) file.delete();
                    file = new File(getExternalFilesDir(null),
                            singleton.getAndroidID() + ".tflite");
                    if (file.exists()) file.delete();
                } catch (Exception e) {
                    Log.d(TAG, String.format("===== EXCEPTION:" + e.getMessage()));
                }
            }
        });

        // save buttom callback
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View arg0) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            saveButton.setBackgroundColor(Color.YELLOW);
                            String host = getResources().getString(R.string.trainer);
                            URL url = new URL(host + "/points?user=" + singleton.getAndroidID());
                            HttpURLConnection httpCon = (HttpURLConnection) url.openConnection();
                            httpCon.setRequestMethod("POST");
                            // httpCon.connect();
                            httpCon.setDoOutput(true);
                            httpCon.setDoInput(false);
                            FileInputStream fis = createInputStream("points.csv");
                            long flen = getFileLength("points.csv");
                            httpCon.setRequestProperty("Content-Length", String.valueOf(flen));
                            if (fis == null) {
                                respcode = 500;
                                threadFinished = true;
                                return;
                            }
                            byte[] buf = new byte[1024];
                            int len;
                            while ((len = fis.read(buf)) > 0) {
                                httpCon.getOutputStream().write(buf, 0, len);
                            }
                            fis.close();
                            // httpCon.getContent();
                            respcode = httpCon.getResponseCode();
                            httpCon.disconnect();
                            threadFinished = true;
                        } catch (Exception e) {
                            Log.d(TAG, String.format("===== EXCEPTION:" + e.getMessage()));
                            threadFinished = true;
                            respcode = 0;
                            return;
                        }
                    }
                }).start();

                while (!threadFinished) {  // wait thread to finish
                    try {
                        Thread.sleep(50);
                    } catch (Exception e) {
                    }
                }

                // inform user
                if (respcode == 200) {
                    saveButton.setBackgroundColor(Color.GREEN);
                } else {
                    saveButton.setBackgroundColor(Color.YELLOW);
                }
            }
        });


        // load buttom callback
        loadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View arg0) {
                // download file
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        loadButton.setBackgroundColor(Color.YELLOW);
                        int count = 0;
                        byte bt = 0;
                        try {
                            File file = new File(getExternalFilesDir(null),
                                    singleton.getAndroidID() + ".tflite");
                            if (file.exists() && file.length() > 0) {
                                respcode = 200;
                                threadFinished = true;
                                loadButton.setBackgroundColor(Color.RED);
                                return;
                            }
                            FileOutputStream fos = createOutputStream(
                                    singleton.getAndroidID() + ".tflite");
                            String host = getResources().getString(R.string.trainer);
                            URL url = new URL(host + "/model?user=" + singleton.getAndroidID());
                            HttpURLConnection httpCon = (HttpURLConnection) url.openConnection();
                            httpCon.setRequestMethod("GET");
                            httpCon.setDoOutput(false);
                            httpCon.setDoInput(true);
                            //DataInputStream dis = new DataInputStream(httpCon.getInputStream());
                            respcode = httpCon.getResponseCode();
                            if (respcode == 200) {
                                byte[] buf = new byte[1024];
                                int len;
                                while ((len = httpCon.getInputStream().read(buf)) > 0) {
                                    fos.write(buf, 0, len);
                                }
                                fos.close();
                                // httpCon.getContent();
                                httpCon.disconnect();
                                threadFinished = true;
                            }
                        } catch (Exception e) {
                            Log.d(TAG, String.format("==== EXCEPTION:" + e.toString()));
                            threadFinished = true;
                            respcode = 0;
                            return;
                        }
                    }
                }).start();

                while (!threadFinished) {  // wait thread to finish
                    try {
                        Thread.sleep(50);
                    } catch (Exception e) {
                    }
                }

                // inform user
                if (respcode == 200) {
                    loadButton.setBackgroundColor(Color.RED);
                    singleton.setState(2);
                } else loadButton.setBackgroundColor(Color.YELLOW);
            }
        });

        AndroidPacketCreator packetCreator = processor.getPacketCreator();
        Map<String, Packet> inputSidePackets = new HashMap<>();
        inputSidePackets.put(INPUT_NUM_FACES_SIDE_PACKET_NAME, packetCreator.createInt32(NUM_FACES));
        processor.setInputSidePackets(inputSidePackets);
        // processor.addPacketCallback(OUTPUT_LANDMARKS_STREAM_NAME, new FaceProcessor());
        processor.addPacketCallback(
                OUTPUT_LANDMARKS_STREAM_NAME,
                (packet) -> {
                    // Log.v(TAG, "Received multi face landmarks packet.");
                    List<NormalizedLandmarkList> multiFaceLandmarks =
                            PacketGetter.getProtoVector(packet, NormalizedLandmarkList.parser());

                    // packet received HERE
                    if (multiFaceLandmarks.isEmpty()) return;   // no face detected
                    NormalizedLandmarkList landmarks = multiFaceLandmarks.get(0);  // first face

                   // process landmarks
                    faceProcessor.process(landmarks);

                    // print messages from face processor
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            message = singleton.getMessage();
                            msgView.setText(message);
                            message2 = singleton.getStatus();
                            msgView2.setTextColor(singleton.getMsgColor());
                            msgView2.setText(message2);
                        }
                    });
                });

    }


    @Override
    public void onCreateContextMenu(ContextMenu menu, View v,
                                    ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_main, menu);
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        menu.findItem(R.id.action_url).getActionView().setEnabled(true);
        ((android.widget.EditText) menu.findItem(R.id.action_url).getActionView()).setText(getString(R.string.robot));
        urlText = ((android.widget.EditText) menu.findItem(R.id.action_url).getActionView());
        urlText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean hasFocus) {
                if (hasFocus) {
                    //user has focused
                } else {
                    //focus has stopped perform your desired action
                    singleton.setRobot(urlText.getText().toString());
                    robotControl.connect();
                    singleton.setMsgColor(Color.BLACK);
                    if (robotControl.isConnected()) singleton.setStatus("CONNECTED");
                    else singleton.setStatus("DISCONNECTED");
                    singleton.setInterfaceOn(false);
                }
            }
        });

        menu.findItem(R.id.action_vel).getActionView().setEnabled(true);
        ((android.widget.EditText) menu.findItem(R.id.action_vel).getActionView()).setText(getString(R.string.vlin));
        linvel = ((android.widget.EditText) menu.findItem(R.id.action_vel).getActionView());
        linvel.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean hasFocus) {
                if (hasFocus) {
                    //user has focused
                } else {
                    //focus has stopped perform your desired action
                    singleton.setVlin(Double.parseDouble(linvel.getText().toString()));
                }
            }
        });

        menu.findItem(R.id.action_rotvel).getActionView().setEnabled(true);
        ((android.widget.EditText) menu.findItem(R.id.action_rotvel).getActionView()).setText(getString(R.string.wrot));
        rotvel = ((android.widget.EditText) menu.findItem(R.id.action_rotvel).getActionView());
        rotvel.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean hasFocus) {
                if (hasFocus) {
                    //user has focused
                } else {
                    //focus has stopped perform your desired action
                    singleton.setWrot(Double.parseDouble(rotvel.getText().toString())*Math.PI/180);
                }
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        // int id = item.getItemId();
        return true;
    }
}
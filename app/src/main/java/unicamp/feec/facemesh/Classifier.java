package unicamp.feec.facemesh;

import org.tensorflow.lite.Interpreter;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import android.content.Context;



public class Classifier {
    private static final String LOG_TAG = Classifier.class.getSimpleName();

    private static final int INPUT_SIZE = 27;       //  dists
    private static final int RESULTS_TO_SHOW = 5;   // expressions
    private static final int INPUT_TYPE_SIZE = 4;   // float size

    private final Interpreter mInterpreter;
    private final ByteBuffer mData;
    private final float[][] mResult = new float[1][RESULTS_TO_SHOW];
    private final GlobalData singleton = GlobalData.getInstance();


    public Classifier() throws IOException {
        mInterpreter = new Interpreter(loadModelFile());
        mData = ByteBuffer.allocateDirect(INPUT_TYPE_SIZE * INPUT_SIZE);
        mData.order(ByteOrder.nativeOrder());
    }

    public float[] getResult(float[] input) {
        mData.rewind();
        for(float flt: input) {
            mData.putFloat(flt);
        }
        mInterpreter.run(mData, mResult);
        return mResult[0];
    }

    private File loadModelFile() throws IOException {
        Context ctx = singleton.getContext();
        File file = new File(ctx.getExternalFilesDir(null),
                singleton.getAndroidID() + ".tflite");
        return file;
    }

}



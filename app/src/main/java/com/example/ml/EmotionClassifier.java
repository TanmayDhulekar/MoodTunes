package com.example.ml;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/**
 * TensorFlow Lite FER+ facial emotion classifier using ferplus_model_pd_best.tflite from assets.
 */
public class EmotionClassifier {

    public static final String MODEL_FILE = "ferplus_model_pd_best.tflite";
    private static final float INPUT_SCALE = 1f / 255f;

    public static final String[] LABELS = {
            "neutral",
            "happy",
            "surprised",
            "sad",
            "anger",
            "disgust",
            "fear",
            "contempt"
    };

    private final Interpreter interpreter;
    private final int intH;
    private final int intW;
    private final int intC;
    private final int numClasses;
    private final ByteBuffer inputBuffer;

    public EmotionClassifier(Context context) throws IOException {
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(2);
        interpreter = new Interpreter(loadModel(context), options);
        int[] in = interpreter.getInputTensor(0).shape();
        int[] out = interpreter.getOutputTensor(0).shape();
        intH = in[1];
        intW = in[2];
        intC = in[3];
        numClasses = out[out.length - 1];
        inputBuffer = ByteBuffer.allocateDirect(4 * intH * intW * intC).order(ByteOrder.nativeOrder());
    }

    public static boolean isModelAssetPresent(Context context) {
        if (context == null) return false;
        try (AssetFileDescriptor ignored = context.getAssets().openFd(MODEL_FILE)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private MappedByteBuffer loadModel(Context context) throws IOException {
        try (AssetFileDescriptor fd = context.getAssets().openFd(MODEL_FILE);
             FileInputStream stream = new FileInputStream(fd.getFileDescriptor());
             FileChannel channel = stream.getChannel()) {
            return channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fd.getStartOffset(),
                    fd.getDeclaredLength()
            );
        }
    }

    public synchronized float[] classify(Bitmap face) {
        Bitmap scaled = Bitmap.createScaledBitmap(face, intW, intH, true);
        int[] pixels = new int[intW * intH];
        scaled.getPixels(pixels, 0, intW, 0, 0, intW, intH);

        inputBuffer.clear();
        for (int p : pixels) {
            int red = (p >> 16) & 0xFF;
            int green = (p >> 8) & 0xFF;
            int blue = p & 0xFF;
            float gray = (0.299f * red + 0.587f * green + 0.114f * blue) * INPUT_SCALE;
            for (int c = 0; c < intC; c++) {
                inputBuffer.putFloat(gray);
            }
        }

        inputBuffer.rewind();
        float[][] output = new float[1][numClasses];
        interpreter.run(inputBuffer, output);
        return softmax(output[0]);
    }

    private float[] softmax(float[] v) {
        float max = v[0];
        for (float x : v) {
            max = Math.max(max, x);
        }
        float total = 0f;
        float[] e = new float[v.length];
        for (int i = 0; i < v.length; i++) {
            e[i] = (float) Math.exp(v[i] - max);
            total += e[i];
        }
        for (int i = 0; i < v.length; i++) {
            e[i] /= total;
        }
        return e;
    }

    public synchronized void close() {
        interpreter.close();
    }
}

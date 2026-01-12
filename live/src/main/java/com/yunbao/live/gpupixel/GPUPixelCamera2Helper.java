package com.yunbao.live.gpupixel;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.util.Size;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import com.pixpark.gpupixel.GPUPixel;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Camera2 的帧采集助手（输出 RGBA）
 *
 * - 参考 GPUPixel 官方 demo 的 Camera2Helper（做了包名/可切换前后摄调整）
 * - 仅负责采集与格式转换，不做美颜处理
 */
public class GPUPixelCamera2Helper {

    private static final String TAG = "GPUPixelCamera2";

    public interface FrameCallback {
        void onFrameAvailable(byte[] rgbaData, int width, int height);
    }

    private final Context mContext;
    private FrameCallback mFrameCallback;

    private CameraDevice mCameraDevice;
    private CameraCaptureSession mCaptureSession;
    private ImageReader mImageReader;
    private Size mPreviewSize;
    private HandlerThread mBackgroundThread;
    private Handler mBackgroundHandler;
    private final Semaphore mCameraOpenCloseLock = new Semaphore(1);
    private int mSensorOrientation;
    private boolean mIsCameraOpened;
    private int mCameraFacing = CameraCharacteristics.LENS_FACING_FRONT;
    private int mTargetWidth = 1280;
    private int mTargetHeight = 720;

    public GPUPixelCamera2Helper(Context context) {
        mContext = context.getApplicationContext();
    }

    public void setFrameCallback(FrameCallback callback) {
        mFrameCallback = callback;
    }

    public void setCameraFacing(int facing) {
        mCameraFacing = facing;
    }

    public int getCameraFacing() {
        return mCameraFacing;
    }

    public void setTargetSize(int width, int height) {
        mTargetWidth = width;
        mTargetHeight = height;
    }

    public int getSensorOrientation() {
        return mSensorOrientation;
    }

    public boolean isCameraOpened() {
        return mIsCameraOpened;
    }

    public Size getPreviewSize() {
        return mPreviewSize;
    }

    public void startCamera() {
        startBackgroundThread();
        openCamera();
    }

    public void stopCamera() {
        closeCamera();
        stopBackgroundThread();
    }

    private void startBackgroundThread() {
        if (mBackgroundThread != null) return;
        mBackgroundThread = new HandlerThread("GPUPixelCamera2");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
    }

    private void stopBackgroundThread() {
        if (mBackgroundThread != null) {
            mBackgroundThread.quitSafely();
            try {
                mBackgroundThread.join();
            } catch (InterruptedException ignored) {
            }
            mBackgroundThread = null;
            mBackgroundHandler = null;
        }
    }

    @SuppressLint("MissingPermission")
    private void openCamera() {
        if (ActivityCompat.checkSelfPermission(mContext, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "No CAMERA permission");
            return;
        }

        CameraManager manager = (CameraManager) mContext.getSystemService(Context.CAMERA_SERVICE);
        try {
            String cameraId = getCameraId(manager, mCameraFacing);
            if (cameraId == null) {
                Log.e(TAG, "Cannot find cameraId for facing=" + mCameraFacing);
                return;
            }

            CameraCharacteristics characteristics = manager.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map =
                    characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) {
                Log.e(TAG, "Cannot get stream configuration map");
                return;
            }

            mSensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            mPreviewSize = chooseOptimalSize(map.getOutputSizes(SurfaceTexture.class), mTargetWidth, mTargetHeight);

            mImageReader = ImageReader.newInstance(
                    mPreviewSize.getWidth(), mPreviewSize.getHeight(), ImageFormat.YUV_420_888, 2);
            mImageReader.setOnImageAvailableListener(mOnImageAvailableListener, mBackgroundHandler);

            if (!mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                throw new RuntimeException("Time out waiting to lock camera opening.");
            }

            manager.openCamera(cameraId, mStateCallback, mBackgroundHandler);
        } catch (Throwable e) {
            Log.e(TAG, "openCamera fail", e);
        }
    }

    private String getCameraId(CameraManager manager, int facing) {
        try {
            for (String cameraId : manager.getCameraIdList()) {
                CameraCharacteristics characteristics = manager.getCameraCharacteristics(cameraId);
                Integer f = characteristics.get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == facing) {
                    return cameraId;
                }
            }
            if (manager.getCameraIdList().length > 0) {
                return manager.getCameraIdList()[0];
            }
        } catch (CameraAccessException e) {
            Log.e(TAG, "getCameraId fail", e);
        }
        return null;
    }

    private Size chooseOptimalSize(Size[] choices, int width, int height) {
        List<Size> list = Arrays.asList(choices);
        Collections.sort(list, new Comparator<Size>() {
            @Override
            public int compare(Size lhs, Size rhs) {
                return Long.signum((long) rhs.getWidth() * rhs.getHeight()
                        - (long) lhs.getWidth() * lhs.getHeight());
            }
        });
        for (Size option : list) {
            if (option.getWidth() <= width && option.getHeight() <= height) {
                return option;
            }
        }
        return list.get(list.size() - 1);
    }

    private final CameraDevice.StateCallback mStateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            mCameraOpenCloseLock.release();
            mCameraDevice = cameraDevice;
            createCaptureSession();
            mIsCameraOpened = true;
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
            mCameraOpenCloseLock.release();
            cameraDevice.close();
            mCameraDevice = null;
            mIsCameraOpened = false;
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int error) {
            mCameraOpenCloseLock.release();
            cameraDevice.close();
            mCameraDevice = null;
            mIsCameraOpened = false;
            Log.e(TAG, "Camera error=" + error);
        }
    };

    private void createCaptureSession() {
        try {
            if (mCameraDevice == null || mImageReader == null) return;
            final CaptureRequest.Builder builder =
                    mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            builder.addTarget(mImageReader.getSurface());
            builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH);

            mCameraDevice.createCaptureSession(
                    Collections.singletonList(mImageReader.getSurface()),
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(@NonNull CameraCaptureSession session) {
                            mCaptureSession = session;
                            try {
                                mCaptureSession.setRepeatingRequest(builder.build(), null, mBackgroundHandler);
                            } catch (CameraAccessException e) {
                                Log.e(TAG, "setRepeatingRequest fail", e);
                            }
                        }

                        @Override
                        public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                            Log.e(TAG, "createCaptureSession onConfigureFailed");
                        }
                    },
                    mBackgroundHandler
            );
        } catch (Throwable e) {
            Log.e(TAG, "createCaptureSession fail", e);
        }
    }

    private void closeCamera() {
        try {
            mCameraOpenCloseLock.acquire();
            if (mCaptureSession != null) {
                mCaptureSession.close();
                mCaptureSession = null;
            }
            if (mCameraDevice != null) {
                mCameraDevice.close();
                mCameraDevice = null;
            }
            if (mImageReader != null) {
                mImageReader.close();
                mImageReader = null;
            }
            mIsCameraOpened = false;
        } catch (InterruptedException e) {
            Log.e(TAG, "closeCamera interrupted", e);
        } finally {
            mCameraOpenCloseLock.release();
        }
    }

    private final ImageReader.OnImageAvailableListener mOnImageAvailableListener =
            new ImageReader.OnImageAvailableListener() {
                @Override
                public void onImageAvailable(ImageReader reader) {
                    Image image = null;
                    try {
                        image = reader.acquireLatestImage();
                        if (image == null) return;
                        if (mFrameCallback != null) {
                            byte[] rgba = GPUPixel.YUV_420_888toRGBA(image);
                            mFrameCallback.onFrameAvailable(rgba, image.getWidth(), image.getHeight());
                        }
                    } catch (Throwable e) {
                        Log.e(TAG, "onImageAvailable fail", e);
                    } finally {
                        if (image != null) {
                            image.close();
                        }
                    }
                }
            };
}



package io.opoinstall.cocos;

import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import com.cocos.lib.CocosHelper;
import com.cocos.lib.CocosJavascriptJavaBridge;
import com.cocos.lib.GlobalObject;
import com.opoinstall.api.OpoData;
import com.opoinstall.api.OpoError;
import com.opoinstall.api.OpoInstall;
import com.opoinstall.api.ResultCallBack;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class OpoInstallPlugin {

    private static final String TAG = "OpoInstallPlugin";

    private static volatile boolean initialized = false;
    private static boolean registerWakeup = false;
    private static OpoData wakeupDataHolder = null;
    private static Intent wakeupIntent = null;
    private static OpoInstall opoInstall = null;
    private static String configJson = null;

    private final static String CALLBACK_PATTERN = "OpoInstall.%s(%s);";
    private final static String CALLBACK_INSTALL = "_installCallback";
    private final static String CALLBACK_WAKEUP = "_wakeupCallback";
    private final static String CALLBACK_SHARE = "_shareCallback";

    private static Handler uiHandler = new Handler(Looper.getMainLooper());
    private static void runOnUiThread(Runnable action) {
        if (Thread.currentThread() != Looper.getMainLooper().getThread()) {
            uiHandler.post(action);
        } else {
            action.run();
        }
    }

    private static boolean hasTrue(JSONObject jsonObject, String key) {
        if (jsonObject.has(key)) {
            return jsonObject.optBoolean(key, false);
        }
        return false;
    }

    /**
     * 新 SDK 不再提供预初始化接口，保留空实现以兼容旧调用
     */
    public static void preInit() {
        Log.d(TAG, "preInit is not supported by current sdk");
    }

    public static void config(final String jsonStr) {
        Log.d(TAG, "config jsonStr=" + jsonStr);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                configJson = jsonStr;
                if (opoInstall != null) {
                    applyConfig(opoInstall, configJson);
                }
            }
        });
    }

    public static void init() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getOpoInstall();
            }
        });
    }

    public static void getInstall(final int s) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getOpoInstall().getInstallParam(s, new ResultCallBack<OpoData>() {
                    @Override
                    public void onResult(OpoData opData) {
                        final JSONObject jsonObject = toJson(opData);
                        putRetry(jsonObject, false);
                        sendToScript(CALLBACK_INSTALL, jsonObject);
                    }

                    @Override
                    public void onError(OpoError opError) {
                        final JSONObject jsonObject = new JSONObject();
                        putRetry(jsonObject, opError != null && opError.shouldRetry());
                        sendToScript(CALLBACK_INSTALL, jsonObject);
                    }
                });
            }
        });
    }

    @Deprecated
    public static void getInstallCanRetry(final int s) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getOpoInstall().getInstallParam(s, new ResultCallBack<OpoData>() {
                    @Override
                    public void onResult(OpoData opData) {
                        final JSONObject jsonObject = toJson(opData);
                        putRetry(jsonObject, false);
                        // 废弃 retry
                        putRetryField(jsonObject, false);
                        sendToScript(CALLBACK_INSTALL, jsonObject);
                    }

                    @Override
                    public void onError(OpoError opError) {
                        boolean shouldRetry = opError != null && opError.shouldRetry();
                        final JSONObject jsonObject = new JSONObject();
                        putRetry(jsonObject, shouldRetry);
                        putRetryField(jsonObject, shouldRetry);
                        sendToScript(CALLBACK_INSTALL, jsonObject);
                    }
                });
            }
        });
    }

    public static void registerWakeup() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Log.d(TAG, "registerWakeup");
                registerWakeup = true;
                if (wakeupDataHolder != null) {
                    sendWakeup(wakeupDataHolder);
                    wakeupDataHolder = null;
                }
            }
        });
    }

    public static void getWakeup(Intent intent) {
        if (initialized) {
            getOpoInstall().handleDeepLink(intent, new ResultCallBack<OpoData>() {
                @Override
                public void onResult(OpoData opData) {
                    if (registerWakeup) {
                        sendWakeup(opData);
                    } else {
                        wakeupDataHolder = opData == null ? new OpoData() : opData;
                    }
                }

                @Override
                public void onError(OpoError opError) {
                    Log.d(TAG, "handleDeepLink " + opError);
                    if (registerWakeup) {
                        sendWakeup(null);
                    } else {
                        wakeupDataHolder = new OpoData();
                    }
                }
            });
        } else {
            wakeupIntent = intent;
        }
    }

    private static void sendWakeup(OpoData opData) {
        if (opData == null) {
            opData = new OpoData();
        }
        final JSONObject jsonObject = toJson(opData);
        sendToScript(CALLBACK_WAKEUP, jsonObject);
    }

    public static void reportRegister() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getOpoInstall().register();
            }
        });
    }

    // js 那边函数签名不能设置为 J -> long ，所以修改为 I -> int
    public static void reportEffectPoint(final String pointId, final int pointValue, final String extraJson) {
        Log.d(TAG, "reportEffectPoint " + extraJson);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Map<String, String> extraMap = new HashMap<>();
                // extraJson to Map
                try {
                    JSONObject jsonObject = new JSONObject(extraJson);
                    Iterator<String> keys = jsonObject.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        String value = jsonObject.optString(key);
                        extraMap.put(key, value);
                    }
                } catch (JSONException e) {
                    // throw new RuntimeException(e);
                    Log.e(TAG, "reportEffectPoint parse error");
                }

                getOpoInstall().saveEvent(pointId, pointValue, extraMap);
            }
        });
    }

    public static void reportShare(final String shareCode, final String sharePlatform) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                getOpoInstall().reportShare(shareCode, sharePlatform, new ResultCallBack<Boolean>() {
                    @Override
                    public void onResult(Boolean result) {
                        final JSONObject jsonObject = new JSONObject();
                        putRetry(jsonObject, false);
                        sendToScript(CALLBACK_SHARE, jsonObject);
                    }

                    @Override
                    public void onError(OpoError opError) {
                        final JSONObject jsonObject = new JSONObject();
                        putRetry(jsonObject, opError != null && opError.shouldRetry());
                        sendToScript(CALLBACK_SHARE, jsonObject);
                    }
                });
            }
        });
    }

    private static OpoInstall getOpoInstall() {
        if (opoInstall == null) {
            opoInstall = OpoInstall.initialize(GlobalObject.getActivity().getApplicationContext());
            applyConfig(opoInstall, configJson);
            opoInstall.start(GlobalObject.getActivity());
            initialized = true;
            if (wakeupIntent != null) {
                getWakeup(wakeupIntent);
                wakeupIntent = null;
            }
        }
        return opoInstall;
    }

    private static void applyConfig(OpoInstall sdk, String jsonStr) {
        if (TextUtils.isEmpty(jsonStr)) {
            return;
        }
        // 新 SDK 仅支持 androidId、simulatorDisabled 配置，
        // adEnabled/oaid/gaid/imei/macAddress/serialNumber 等配置已不再支持
        try {
            JSONObject jsonObject = new JSONObject(jsonStr);
            if (jsonObject.has("androidId")) {
                String androidId = jsonObject.optString("androidId");
                if (TextUtils.isEmpty(androidId)) {
                    sdk.disableFetchAndroidId();
                } else {
                    sdk.setAndroidId(androidId);
                }
            }
            if (hasTrue(jsonObject, "simulatorDisabled")) {
                sdk.disableCheckSimulator();
            }
        } catch (JSONException e) {
            // throw new RuntimeException(e);
            Log.e(TAG, "config parse error");
        }
    }

    private static JSONObject toJson(OpoData opData) {
        JSONObject jsonObject = new JSONObject();
        if (opData == null) return jsonObject;
        try {
            jsonObject.put("channelCode", opData.getChannelCode());
            jsonObject.put("bindData", opData.getBindData());
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return jsonObject;
    }

    private static void putRetry(JSONObject jsonObject, boolean shouldRetry) {
        try {
            jsonObject.put("shouldRetry", shouldRetry);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private static void putRetryField(JSONObject jsonObject, boolean retry) {
        try {
            jsonObject.put("retry", retry);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private static void sendToScript(String method, JSONObject data) {
        final String evalStr = String.format(CALLBACK_PATTERN, method, JSONObject.quote(data.toString()));
        Log.d(TAG, evalStr);
        CocosHelper.runOnGameThread(new Runnable() {
            @Override
            public void run() {
                CocosJavascriptJavaBridge.evalString(evalStr);
            }
        });
    }
}


import { native, sys } from 'cc';

const java_class_name = "io/opoinstall/cocos/OpoInstallPlugin";
const iOS_class_bridge = "IOSOpoInstallBridge";
const iOS_class_init = "OpoInstall";

export class OpoInstallPlugin {

    private static installCallback;
    private static wakeupCallback;
    private static shareCallback;

    public static preInit() {
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "preInit", "()V");
        } else {
            console.info("此方法仅适用于Android平台");
        }
    }

    public static configAndroid(options: Object) {
        if (sys.OS.ANDROID == sys.os) {
            var jsonStr = JSON.stringify(options);
            native.reflection.callStaticMethod(java_class_name, "config", "(Ljava/lang/String;)V", jsonStr);
        } else {
            console.info("此方法仅适用于Android平台");
        }
    }

    public static configIOS(options: Object) {
        if (sys.OS.IOS == sys.os) {
            var jsonStr = JSON.stringify(options);
            native.reflection.callStaticMethod(iOS_class_init, "config:", jsonStr);
        } else {
            console.info("此方法仅适用于iOS平台");
        }
    }

    public static init() {
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "init", "()V");
        } else {
            (native.reflection as any).callStaticMethod(iOS_class_init, "init");
        }
    }

    public static getInstall(s: number, callback: Function) {
        this.installCallback = callback;
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "getInstall", "(I)V", s);
        } else {
            // iOS 通过字符串传递超时时间，不设上下限；非正数时原生回退 15 秒
            const timeout = (typeof s === 'number' && isFinite(s) && s > 0) ? s : 15;
            (native.reflection as any).callStaticMethod(iOS_class_bridge, "getInstall:", String(timeout));
        }
    }

    public static getInstallCanRetry(s: number, callback: Function) {
        this.installCallback = callback;
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "getInstallCanRetry", "(I)V", s);
        } else {
            console.info("此方法仅适用于Android平台");
        }
    }

    public static registerWakeUpHandler(callback: Function) {
        this.wakeupCallback = callback;
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "registerWakeup", "()V");
        } else {
            (native.reflection as any).callStaticMethod(iOS_class_bridge, "registerWakeup");
        }
    }

    public static reportRegister() {
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "reportRegister", "()V");
        } else {
            (native.reflection as any).callStaticMethod(iOS_class_bridge, "reportRegister");
        }
    }

    public static reportEffectPoint(pointId: string, pointValue: number, extraParam?: Object) {
        if (sys.OS.ANDROID == sys.os) {
            var jsonStr = "{}";
            if (extraParam) {
                jsonStr = JSON.stringify(extraParam);
            }
            native.reflection.callStaticMethod(java_class_name, "reportEffectPoint", "(Ljava/lang/String;ILjava/lang/String;)V", pointId, pointValue, jsonStr);
        } else {
            var jsonStr = "{}";
            if (extraParam) {
                jsonStr = JSON.stringify(extraParam);
            }
            native.reflection.callStaticMethod(iOS_class_bridge, "reportEffectPoint:Value:effectDictionary:", pointId, pointValue, jsonStr);
        }
    }

    public static reportShare(shareCode: string, sharePlatform: string, callback: Function) {
        this.shareCallback = callback
        if (sys.OS.ANDROID == sys.os) {
            native.reflection.callStaticMethod(java_class_name, "reportShare", "(Ljava/lang/String;Ljava/lang/String;)V", shareCode, sharePlatform);
        } else {
            native.reflection.callStaticMethod(iOS_class_bridge, "reportShare:sharePlatform:", shareCode, sharePlatform);
        }
    }

    private static parseCallbackResult(result: any): any {
        if (typeof result === 'string') {
            try {
                return JSON.parse(result);
            } catch (error) {
                console.warn('OpoInstall callback parse error:', error, result);
                return {};
            }
        }
        return result || {};
    }

    private static _installCallback(result: any) {
        if (typeof this.installCallback === 'function') {
            this.installCallback(OpoInstallPlugin.parseCallbackResult(result));
        }
    }

    private static _wakeupCallback(result: any) {
        if (typeof this.wakeupCallback === 'function') {
            this.wakeupCallback(OpoInstallPlugin.parseCallbackResult(result));
        }
    }

    private static _shareCallback(result: any) {
        if (typeof this.shareCallback === 'function') {
            this.shareCallback(OpoInstallPlugin.parseCallbackResult(result));
        }
    }

}

(window as any).OpoInstall = OpoInstallPlugin;

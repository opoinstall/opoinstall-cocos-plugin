# Android 集成指南

**版本升级时会增删一些文件，请对比最新的文件，进行添加和删除**  
**版本升级时会增删一些接口，请认真查看文档进行升级**  

## 导出工程
- 在菜单 `项目` -> `构建发布` 弹框中，发布平台选择 `Android`，填写其他配置，最后点击 `构建`
- 构建完成后，使用 `Android Studio` 打开位于 `${projectDir}/build/android/proj` 的 Android 工程。

## 拷贝文件
- 将 `Android` 目录下的 `src` 文件夹下的内容拷贝到项目的 `app/src` 目录下
- 将 `Android` 目录下的 `libs` 文件下的 jar 文件拷贝到项目的 `app/libs` 目录下


![android 项目结构示例](./android_project.png)


> 注意：请开发者在进行升级时，重新拷贝并覆盖旧的文件，删除低版本SDK  

## 配置项目

### 添加应用权限

在 `AndroidManifest.xml` 中添加 opoinstall 需要的权限

``` xml
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>
```

### 配置 AppKey 和 scheme
前往 [opoinstall 控制台](https://developer.opoinstall.com/) ，进入应用，选择 “Android集成”，切换到“Android应用配置”，获取应用的 AppKey 和 scheme。  

#### AppKey 配置
在 `AndroidManifest.xml` 的 `application` 标签中添加

``` xml
    <meta-data
        android:name="com.opoinstall.APP_KEY"
        android:value="opoinstall为应用分配的appkey"/>
```
#### scheme 配置
- 将启动 `AppActivity` 修改为 opoinstall 提供的 `OpoInstallActivity`
- 给启动 `OpoInstallActivity` 添加 `android:launchMode="singleTask"` 属性
- 给启动 `OpoInstallActivity` 添加 `scheme` 配置

最终 `AndroidManifest.xml` 中启动页的配置大致如下
``` xml
    <activity
        android:name="io.opoinstall.cocos.OpoInstallActivity"
        android:screenOrientation="sensorLandscape"
        android:configChanges="orientation|keyboardHidden|screenSize|screenLayout"
        android:label="@string/app_name"
        android:theme="@android:style/Theme.NoTitleBar.Fullscreen"
        android:launchMode="singleTask"
        android:exported="true">

        <intent-filter>
            <action android:name="android.intent.action.MAIN" />

            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>

        <intent-filter>
            <action android:name="android.intent.action.VIEW"/>
            <category android:name="android.intent.category.DEFAULT"/>
            <category android:name="android.intent.category.BROWSABLE"/>
            <data android:scheme="opoinstall为应用分配的scheme"/>
        </intent-filter>
    </activity>
```
> 不采用使用 `OpoInstallActivity` 的方式时，可以将 `OpoInstallActivity` 中的相关代码拷贝到 `AppActivity` 中；开发者升级时，也需要对照 `OpoInstallActivity` 的修改对 `AppActivity` 做相应的修改。

#### 混淆配置
由于是基于反射机制实现 JavaScript 与 Android 系统原生通信，因此需要在 Android 工程中进行混淆配置。   
修改项目的 `app/proguard-rules.pro` 文件，在后面添加下面配置
```
-keep public class io.opoinstall.cocos.** { *; }
-dontwarn io.opoinstall.cocos.**
```

## 其它

#### 初始化前配置
此配置接口用于设置设备信息相关配置，需要在调用 `init` 之前调用。
``` js
    var options = {
        androidId : "",
        simulatorDisabled : true
    }
    OpoInstallPlugin.configAndroid(options);
```
传入参数说明：   
| 参数名| 参数类型 | 描述 |  
| --- | --- | --- |
| androidId| string | 传入设备的 android_id，SDK 将不再获取；传入空字符串表示不再获取 |
| simulatorDisabled| boolean | 是否禁止 SDK 检测模拟器 |

> 说明：新版本 SDK 已不再读取 imei、mac 地址、oaid、gaid、serialNumber 等设备信息，`adEnabled`、`imei`、`macAddress`、`oaid`、`gaid` 等旧参数会被忽略。

//
//  IOSOpoInstallDelegate.h
//  hello_world-mobile
//
//  Created by cooper on 2018/6/26.
//

#import <Foundation/Foundation.h>
#import "OpoInstallSDK.h"
#import "OpoInstall.h"
#import <AdSupport/AdSupport.h>
#import <AppTrackingTransparency/AppTrackingTransparency.h>//苹果新隐私政策


#include "application/ApplicationManager.h"
#include "cocos/bindings/jswrapper/SeApi.h"

@interface IOSOpoInstallDelegate : NSObject<OpoInstallDelegate>

@property (nonatomic, copy)NSString *wakeUpJson;
@property (nonatomic, assign)BOOL isRegister;

@property (assign, nonatomic) BOOL adEnable;//必要，是否开启广告平台统计功能
@property (copy, nonatomic) NSString *idfaStr;//可选，通过其它插件获取的idfa字符串一般格式为xxxx-xxxx-xxxx-xxxx


+(IOSOpoInstallDelegate *)defaultManager;
+(void)sendWakeUpJsonBack:(NSString *)json;
+(NSString *)jsonStringWithObject:(id)jsonObject;
+(id)jsonStringToObject:(NSString*)jsonString;
@end

//
//  IOSOpoInstallBridge.m
//  start_project-mobile
//
//  Created by cooper on 2018/6/22.
//

#import "IOSOpoInstallBridge.h"
#import "IOSOpoInstallDelegate.h"

static NSString *OpoInstallCachedInstallJSON = nil;
static BOOL OpoInstallInstallFetching = NO;

//using namespace cocos2d;
@implementation IOSOpoInstallBridge

+(void)sendInstallJSON:(NSString *)json{
    std::string jsonStr = [json UTF8String];
    std::string resultStr = [[NSString stringWithFormat:@"OpoInstall._installCallback(%s);", jsonStr.c_str()] UTF8String];
    CC_CURRENT_ENGINE()->getScheduler()->performFunctionInCocosThread([=](){
        se::ScriptEngine::getInstance()->evalString(resultStr.c_str());
    });
}

+(void)getInstall{
    [self getInstall:@"15"];
}

+(void)getInstall:(NSString *)timeout{
    double interval = 15;
    if ([timeout isKindOfClass:[NSString class]] && timeout.length > 0) {
        interval = [timeout doubleValue];
        if (interval <= 0) {
            interval = 15;
        }
    }
    if (interval < 5) {
        interval = 5;
    } 
    [self getInstallWithTimeout:interval];
}

+(void)getInstallWithTimeout:(NSTimeInterval)interval{
    @synchronized([IOSOpoInstallBridge class]) {
        if (OpoInstallCachedInstallJSON.length > 0) {
            [self sendInstallJSON:OpoInstallCachedInstallJSON];
            return;
        }
        if (OpoInstallInstallFetching) {
            return;
        }
        OpoInstallInstallFetching = YES;
    }

    [[OpoInstallSDK defaultManager] getInstallParmsWithTimeoutInterval:interval completed:^(OpoInstallData * _Nullable appData) {
        NSString *channelID = @"";
        NSString *datas = @"";
        if (appData.data) {
            datas = [IOSOpoInstallDelegate jsonStringWithObject:appData.data];
        }
        if (appData.channelCode) {
            channelID = appData.channelCode;
        }
        NSDictionary *installDic = @{@"channelCode":channelID,@"bindData":datas};
        NSString *json = [IOSOpoInstallDelegate jsonStringWithObject:installDic];

        @synchronized([IOSOpoInstallBridge class]) {
            OpoInstallInstallFetching = NO;
            if (channelID.length > 0 || datas.length > 0) {
                // 未开启 ARC 时 static 变量不会持有对象，必须 copy
                OpoInstallCachedInstallJSON = [json copy];
            }
        }
        [self sendInstallJSON:json];
    }];
}
+(void)registerWakeup{
    
    IOSOpoInstallDelegate *callBack = [IOSOpoInstallDelegate defaultManager];
    callBack.isRegister = YES;
    if (callBack.wakeUpJson.length != 0) {
        [IOSOpoInstallDelegate sendWakeUpJsonBack:callBack.wakeUpJson];
        callBack.wakeUpJson = nil;
    }
    
}

+(void)reportRegister{
    
    [OpoInstallSDK reportRegister];
}

+(void)reportEffectPoint:(NSString *)pointId Value:(NSNumber *)pointValue{
    
    [[OpoInstallSDK defaultManager] reportEffectPoint:pointId effectValue:[pointValue longValue]];
}

+(void)reportEffectPoint:(NSString *)pointId Value:(NSNumber *)pointValue effectDictionary:(NSString *)effectDictionary{
    
    id result = [IOSOpoInstallDelegate jsonStringToObject:effectDictionary];
    if (result) {
        NSDictionary *args = (NSDictionary*)result;
        [[OpoInstallSDK defaultManager] reportEffectPoint:pointId effectValue:[pointValue longValue] effectDictionary:args];
    }else{
        [[OpoInstallSDK defaultManager] reportEffectPoint:pointId effectValue:[pointValue longValue]];
    }
}


+(void)reportShare:(NSString*)shareCode sharePlatform:(NSString*)sharePlatform{
    
    [[OpoInstallSDK defaultManager] reportShareParametersWithShareCode:shareCode sharePlatform:sharePlatform completed:^(NSInteger code, NSString * _Nullable msg) {
        BOOL shouldRetry = NO;
        if (code==-1) {
            shouldRetry = YES;
        }
        NSDictionary * resultDic = @{@"shouldRetry":@(shouldRetry),@"message":msg};
        NSString *json = [IOSOpoInstallDelegate jsonStringWithObject:resultDic];
        std::string jsonStr = [json UTF8String];
        std::string funcName = [[NSString stringWithFormat:@"OpoInstall._shareCallback"] UTF8String];
        std::string resultStr = [[NSString stringWithFormat:@"%s(%s);",funcName.c_str(),jsonStr.c_str()] UTF8String];

        CC_CURRENT_ENGINE()->getScheduler()->performFunctionInCocosThread([=](){
            se::ScriptEngine::getInstance()->evalString(resultStr.c_str());
        });
    }];
}


@end

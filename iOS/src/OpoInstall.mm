//
//  OpoInstall.m
//  hello_world-mobile
//
//  Created by cooper on 2018/6/26.
//

#import "OpoInstall.h"
#import "IOSOpoInstallDelegate.h"


@implementation OpoInstall

+(void)config:(NSString*)configJson
{
    if (configJson && configJson.length != 0)
    {
        
        id result = [IOSOpoInstallDelegate jsonStringToObject:configJson];
        if (result) {
            NSDictionary *args = (NSDictionary*)result;
            IOSOpoInstallDelegate *delegate = [IOSOpoInstallDelegate defaultManager];
            
            delegate.adEnable = [args[@"adEnable"] boolValue];
            delegate.idfaStr = args[@"idfaStr"];
        }
    }
}

+ (void)initOpoInstall{
    //iOS14.5苹果隐私政策正式启用
    
    IOSOpoInstallDelegate *delegate = [IOSOpoInstallDelegate defaultManager];
    if (delegate.adEnable) {
        if (@available(iOS 14, *)) {
            [ATTrackingManager requestTrackingAuthorizationWithCompletionHandler:^(ATTrackingManagerAuthorizationStatus status) {
                [self OpInit];
            }];
        }else{
            [self OpInit];
        }
    }else{
        [self OpInit];
    }
    
}

+ (void)OpInit{
    IOSOpoInstallDelegate *delegate = [IOSOpoInstallDelegate defaultManager];
    //广告平台统计，只有需要广告效果监测时才传入 idfa
    if (delegate.adEnable) {
        NSString *idfaStr = delegate.idfaStr;
        if (idfaStr.length == 0) {
            idfaStr = [[[ASIdentifierManager sharedManager] advertisingIdentifier] UUIDString];
        }
        [OpoInstallSDK initWithDelegate:delegate advertisingId:idfaStr];
    } else {
        [OpoInstallSDK initWithDelegate:delegate];
    }
}

+(void)init{
    
    [self initOpoInstall];
}

+(BOOL)setUserActivity:(NSUserActivity*_Nullable)userActivity{
    
    if ([OpoInstallSDK continueUserActivity:userActivity]) {
        
        return YES;
    }
    
    return NO;
}

+(BOOL)setLinkURL:(NSURL *_Nullable)URL{
    
    if ([OpoInstallSDK handLinkURL:URL]) {
        
        return YES;
    }
    
    return NO;
}

@end

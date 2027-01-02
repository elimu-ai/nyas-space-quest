#ifndef Speech_h
#define Speech_h

#include "cocos2d.h"

#if (CC_TARGET_PLATFORM == CC_PLATFORM_ANDROID)
#include "platform/android/jni/JniHelper.h"
#endif

// Says a number out loud, using the device's text-to-speech engine
inline void speakNumber(int number)
{
#if (CC_TARGET_PLATFORM == CC_PLATFORM_ANDROID)
	cocos2d::JniHelper::callStaticVoidMethod("org/cocos2dx/cpp/AppActivity", "speakNumber", number);
#endif
}

#endif

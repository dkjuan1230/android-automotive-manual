package com.autolink.manual.utils;

import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.Log;


/**
 * 车辆相关工具类(车型或者发送机类型等)
 * 采用饿汉式单例模式，在类加载时即获取并缓存车辆信息，因为车联相关的系统属性在系统启动后就不会再改变
 * 保证线程安全且后续调用无性能开销
 */
public class CarUtils {
    private static final String TAG = "CarUtils";
    // 使用 static final，保证只在类加载时初始化一次，并且不可更改，天然线程安全
    private static final CarModel CAR_MODEL;
    private static final CarType CAR_TYPE;
    private static final String CAR_MODEL_SYSTEM_PROPERTIES_NAME = "ro.vendor.oem.cfg.model";
    private static final String CAR_TYPE_SYSTEM_PROPERTIES_NAME = "ro.vendor.oem.cfg.motor.type";

    /**
     * 工具类不应被实例化
     */
    private CarUtils() {
        throw new UnsupportedOperationException("u can't instantiate me...");
    }

    // 用静态代码块在类加载的时候就把车型读取好
    static {
        CarModel tempModel;
        try {
            String systemProperties = getSystemProperties(CAR_MODEL_SYSTEM_PROPERTIES_NAME);
            Log.d(TAG, "车型系统属性 = " + systemProperties);
            if (TextUtils.isEmpty(systemProperties)) {
                tempModel = CarModel.defaultModel();
            } else {
                int value = Integer.parseInt(systemProperties);
                tempModel = CarModel.fromId(value);
            }
        } catch (Exception e) {
            Log.d(TAG, "获取车型异常，使用默认车型");
            tempModel = CarModel.defaultModel();
        }
        CAR_MODEL = tempModel;
        Log.d(TAG, "最终确定车型 = " + CAR_MODEL.name());

        CarType tempType;
        try {
            String systemProperties = getSystemProperties(CAR_TYPE_SYSTEM_PROPERTIES_NAME);
            Log.d(TAG, "发动机类型系统属性 = " + systemProperties);
            if (TextUtils.isEmpty(systemProperties)) {
                tempType = CarType.defaultType();
            } else {
                int value = Integer.parseInt(systemProperties);
                tempType = CarType.fromId(value);
            }
        } catch (Exception e) {
            Log.d(TAG, "获取发动机类型异常，使用默认发动机类型");
            tempType = CarType.defaultType();
        }
        CAR_TYPE = tempType;
        Log.d(TAG, "最终确定发动机类型 = " + CAR_TYPE.name());
    }

    public static CarModel getCarModel() {
        return CAR_MODEL;
    }

    public static CarType getCarType() {
        return CAR_TYPE;
    }

    public static boolean isTram() {
        return CAR_TYPE == CarType.AB;
    }

    public static boolean isN51() {
        return CAR_MODEL == CarModel.N51AB || CAR_MODEL == CarModel.N51AS;
    }

    public static boolean isN50AB_F03() {
        return CAR_MODEL == CarModel.N50AB_F03;
    }

    private static String getSystemProperties(String key) {
        try {
            // 无接口则用反射获取，有公开接口则用公开接口
//            Class<?> sp = Class.forName("android.os.SystemProperties");
//            Method get = sp.getMethod("get", String.class);
//            String value = (String) get.invoke(null, key);
            String value = SystemProperties.get(key);
            Log.d(TAG, "获取 " + key + " 系统属性成功，值 = " + value);
            return value;
        } catch (Exception e) {
            Log.d(TAG, "获取 " + key + " 系统属性失败", e);
            return "";
        }
    }

    public enum CarModel {
        N51AB(0x4),
        N50AB_F03(0x7),
        N50AS(0x8),
        N51AS(0x9);

        private final int id;

        CarModel(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        /**
         * 根据 ID 查找车型，找不到则返回默认车型
         */
        public static CarModel fromId(int id) {
            for (CarModel model : values()) {
                if (model.id == id) {
                    return model;
                }
            }
            return defaultModel();
        }

        /**
         * 默认车型
         */
        public static CarModel defaultModel() {
            return N50AB_F03;
        }
    }

    public enum CarType {
        AB(0x0),
        AS(0x1);

        private final int id;

        CarType(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static CarType fromId(int id) {
            for (CarType type : values()) {
                if (type.id == id) {
                    return type;
                }
            }
            return defaultType();
        }

        public static CarType defaultType() {
            return AB;
        }
    }
}

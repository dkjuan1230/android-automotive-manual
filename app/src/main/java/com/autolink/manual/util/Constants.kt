package com.autolink.manual.util

object Constants {
    const val TAG_DEFAULT = "N80KS"
    const val ARG_COLUMN_COUNT = "column-count"
    const val REX_SPLIT = "::"

    const val KEY_PATH = "path"
    const val KEY_PATH_SEARCH = "search"
    const val KEY_PATH_SPEECHSKILL = "speechskill"
    const val KEY_PATH_USERGUIDE = "userguide"
    const val KEY_PATH_QUICKSTART = "quickstart"
    const val KEY_PATH_HIGHTLIGHT = "hightlight"

    const val KEY_PAGE_QUICKSTART = "quickstartpage"

    const val KEY_ITEM_CLICK = "ItemClick"
    const val KEY_CLOSE_SPEECHSKILL = "speeckSkillClose"
    const val KEY_CLOSE_USERGUIDE = "userGuideClose"
    const val KEY_CLOSE_QUICKSTART = "quickStartClose"
    const val KEY_CLOSE_HIGHTLIGHT = "hightLightClose"
    const val KEY_CLOSE_SEARCH = "searchClose"

//    网络相关
    const val Net_BASE_URL = "https://api.example.invalid"

    const val Net_API_LOGIN = Net_BASE_URL+"api/login/appLogin"                                 //用户静默注册登录
    const val Net_API_LOGINOUT = Net_BASE_URL+"api/login/logout"                                //退出登录

    const val Net_API_GETVERSION = Net_BASE_URL+"api/version/getAppVersion"                     //更新最新app版本
    const val Net_API_GETCONTENTVERSION = Net_BASE_URL+"api/version/getContentVersion"          //回最新的内容版本的下载地址，由前端进行下载
    const val Net_API_UPDATEAPPVERSION = Net_BASE_URL+"api/version/updateAppVersion"            //更新app的版本号，会曺更新内容版本
    const val Net_API_UPDATECONTENTVERSION = Net_BASE_URL+"api/version/updateContentVersion"    //更新内容的版本号

    const val Net_API_GETANSWER = Net_BASE_URL+"api/ai/getAnswer"                               //获取AI回答
    const val Net_API_SAVELOG = Net_BASE_URL+"api/appVisitLog/saveLog"                          //保存访问日志




}
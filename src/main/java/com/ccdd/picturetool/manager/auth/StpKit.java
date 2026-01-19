package com.ccdd.picturetool.manager.auth;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;

/**
 * StpLogic 门面类，管理项目中所有的 StpLogic 账号体系
 * @author He_Fng
 */
public class StpKit {

    public static final String SPACE_STP_LOGIC_NAME = "space";

    /**
     * 默认原生会话对象
     */
    public static final StpLogic DEFAULT = StpUtil.stpLogic;

    /**
     * space 会话对象
     */
    public static final StpLogic SPACE = new StpLogic(SPACE_STP_LOGIC_NAME);

}

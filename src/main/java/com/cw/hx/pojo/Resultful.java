package com.cw.hx.pojo;

import lombok.Data;

@Data//这里是都是私有的，后端最后是对象转json，提供给前端的是json,因为 private 字段不能让外部直接访问，而 Spring Boot 默认使用的 JSON 序列化工具通常通过 公开的 getter 获取字段值。
//@Data 会自动生成 getCode()、getMsg()、getData() 等方法。它本身不负责转 JSON，而是让序列化工具能够读到这些值。

public class Resultful {
    private Integer code;
    private String msg;
    private  Object data;
    public static Resultful success(){
        Resultful resultful=new Resultful();
        resultful.code=1;
        resultful.msg="success";
        return  resultful;
    }
    public static Resultful success(Object object){
        Resultful resultful=new Resultful();
        resultful.code=1;
        resultful.msg="success";
        resultful.data=object;
        return  resultful;
    }
    public static Resultful err(Object object){
        Resultful resultful=new Resultful();
        resultful.code=0;
        resultful.msg=object instanceof String ? (String) object : "操作失败";
        resultful.data=object instanceof String ? null : object;
        return resultful;
    }

}

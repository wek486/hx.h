package com.cw.hx.service.interf;

import java.util.Map;

public interface sign {
    void register(String username, String password);
    Map<String, Object> sign(String username, String password);
}

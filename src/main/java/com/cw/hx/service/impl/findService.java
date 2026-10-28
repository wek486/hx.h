package com.cw.hx.service.impl;

import com.cw.hx.mapper.findmapper;
import com.cw.hx.service.interf.find;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class findService implements find {
    @Autowired
    private findmapper fm;
    public Object find(String category, String sort, Integer pages) {
        Integer page=pages;
        return fm.find(category,sort,page);

    }
}

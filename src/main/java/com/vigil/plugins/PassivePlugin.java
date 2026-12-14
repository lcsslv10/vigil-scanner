package com.vigil.plugins;

import com.vigil.model.Finding;

import java.net.http.HttpResponse;
import java.util.List;

public interface PassivePlugin {
    String getPluginName();
    List<Finding> find(String url, HttpResponse<String> response);
}

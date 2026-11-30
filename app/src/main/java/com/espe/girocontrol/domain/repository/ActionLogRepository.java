package com.espe.girocontrol.domain.repository;

import com.espe.girocontrol.domain.model.ActionLog;

import java.util.List;

public interface ActionLogRepository {

    long insertLog(ActionLog log);

    List<ActionLog> getAllLogs();

    void clearAllLogs();

    int getLogCount();
}

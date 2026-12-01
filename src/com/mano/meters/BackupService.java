package com.mano.meters;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class BackupService extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        try { String s = getSharedPreferences("d", 0).getString("v2", null); if (s != null) Main.writeBackup(this, s); } catch (Exception e) {}
        return false;
    }
    @Override public boolean onStopJob(JobParameters p) { return false; }
}

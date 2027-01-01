package org.suisuinian.birthday;

import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;

public final class UpdateJob extends JobService {
    static final ExecutorService queue=Executors.newSingleThreadExecutor();
    static void schedule(Context c){
        JobScheduler jobs=c.getSystemService(JobScheduler.class);
        if(jobs!=null&&jobs.getPendingJob(2027)==null)
            jobs.schedule(new JobInfo.Builder(2027,new ComponentName(c,UpdateJob.class))
                .setPersisted(true).setPeriodic(TimeUnit.DAYS.toMillis(1)).build());
    }
    @Override public boolean onStartJob(JobParameters params){
        queue.execute(()->{CalendarSync.run(this); jobFinished(params,false);});
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){return false;}
}

package com.jzh.wavewifi;

import android.content.Intent;
import android.os.Bundle;

/** 启动分流：首次安装进导览页，之后直接进工具箱 */
public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean done = getSharedPreferences("gunmu", MODE_PRIVATE).getBoolean("intro_done", false);
        startActivity(new Intent(this, done ? ToolboxActivity.class : IntroActivity.class));
        finish();
    }
}

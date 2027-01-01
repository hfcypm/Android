package lab.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

import lab.common.GreetingMessage;

public final class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TextView message = new TextView(this);
        message.setText(new GreetingMessage().create("Gradle Architecture Lab"));
        message.setTextSize(22);
        setContentView(message);
    }
}

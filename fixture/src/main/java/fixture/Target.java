package fixture.chroma;
public class Target extends android.app.Activity {
    public void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        android.widget.TextView view = new android.widget.TextView(this);
        view.setText(getIntent().getComponent().getClassName());
        setContentView(view);
    }
}

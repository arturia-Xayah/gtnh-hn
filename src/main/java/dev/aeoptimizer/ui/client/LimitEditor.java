package dev.aeoptimizer.ui.client;

public interface LimitEditor {

    boolean isOpen();

    void draw(int x, int y, int width, int height);

    void click(int x, int y, int button);

    void key(char c, int key);

    void tick();
}

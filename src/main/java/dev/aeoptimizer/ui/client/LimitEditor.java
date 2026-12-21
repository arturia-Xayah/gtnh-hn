package dev.aeoptimizer.ui.client;

public interface LimitEditor {

    int BACKGROUND = 0xFF30343E;
    int LABEL = 0xF0F3FA;
    int WARNING = 0xFFB3A7;

    boolean isOpen();

    void resize(int width, int height);

    void draw(int x, int y, int width, int height);

    void click(int x, int y, int button);

    void key(char c, int key);

    void tick();
}

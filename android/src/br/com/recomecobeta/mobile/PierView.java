package br.com.recomecobeta.mobile;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.SparseIntArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.io.IOException;
import java.io.InputStream;

final class PierView extends View {
    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    private static final float ZOOM = 0.75f;
    private static final long STEP_NS = 1_000_000_000 / 60;
    private static final int LEFT = 1, RIGHT = 2, DOWN = 3, UP = 4, JUMP = 5, ACTION = 6, BAG = 7;
    private static final int NONE = -1;
    private static final int[][] ICONS = {{64, 0}, {16, 80}, {32, 80}, {96, 80}};
    private static final String[] ITEMS = {"Machado", "Pedra", "Tronco", "Gravetos"};

    private final PierGame game = new PierGame();
    private final Paint paint = new Paint();
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private final SparseIntArray touch = new SparseIntArray();
    private final boolean[] keys = new boolean[BAG + 1];
    private final Bitmap sheet, items, sky, farol, dock, boat, sand, water, waterDepth, cabin, bar;
    private final Path seabed = makeSeabed();
    private final SoundPool sounds;
    private final int jumpSound;
    private final int[] hotbar = {0, 1, NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE};
    private final int[] backpack = {2, 3, NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE};
    private int selected;
    private boolean inventory;
    private boolean running;
    private boolean pendingJump;
    private boolean pendingAction;
    private long previousTime;
    private long accumulated;
    private long step;
    private float screenScale = 1;
    private float offsetX;
    private float offsetY;

    PierView(Context context) {
        super(context);
        setFocusableInTouchMode(true);
        setContentDescription("Recomeço Beta. Setas para mover, pular, usar e mochila.");
        paint.setFilterBitmap(false);
        sheet = load("Spritesheetudo1.0.png");
        items = load("itens.png");
        sky = load("backgroundPier.png");
        farol = load("casa-farol.png");
        cabin = load("cabine-barco.png");
        bar = load("hotbar.png");
        dock = Bitmap.createBitmap(sheet, 256, 224, 112, 64);
        boat = Bitmap.createBitmap(sheet, 400, 112, 208, 112);
        sand = Bitmap.createBitmap(sheet, 32, 192, 16, 32);
        water = Bitmap.createBitmap(sheet, 0, 208, 16, 16);
        waterDepth = Bitmap.createBitmap(water, 0, 15, 16, 1);
        sounds = new SoundPool.Builder().setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        try (AssetFileDescriptor sample = getContext().getAssets().openFd("jump.wav")) {
            jumpSound = sounds.load(sample, 1);
        } catch (IOException error) {
            throw new IllegalStateException("Som de pulo ausente", error);
        }
    }

    private Bitmap load(String name) {
        try (InputStream file = getContext().getAssets().open(name)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            Bitmap image = BitmapFactory.decodeStream(file, null, options);
            if (image == null) throw new IOException("Imagem inválida");
            return image;
        } catch (IOException error) {
            throw new IllegalStateException("Não foi possível abrir " + name, error);
        }
    }

    void setRunning(boolean value) {
        running = value;
        previousTime = 0;
        accumulated = 0;
        touch.clear();
        java.util.Arrays.fill(keys, false);
        pendingJump = pendingAction = false;
        if (value) invalidate();
    }

    void release() { sounds.release(); }

    private void advance() {
        long now = System.nanoTime();
        if (previousTime != 0 && running && !inventory)
            accumulated += Math.min(now - previousTime, STEP_NS * 4);
        previousTime = now;
        while (accumulated >= STEP_NS) {
            accumulated -= STEP_NS;
            int direction = (pressed(RIGHT) ? 1 : 0) - (pressed(LEFT) ? 1 : 0);
            if (pendingJump && game.grounded && !pressed(DOWN))
                sounds.play(jumpSound, 0.35f, 0.35f, 0, 0, 1);
            game.step(direction, pressed(DOWN), pressed(UP), pendingJump, pendingAction);
            pendingJump = pendingAction = false;
            step++;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        advance();
        canvas.drawColor(Color.BLACK);
        screenScale = Math.min(getWidth() / (float) WIDTH, getHeight() / (float) HEIGHT);
        offsetX = (getWidth() - WIDTH * screenScale) / 2;
        offsetY = (getHeight() - HEIGHT * screenScale) / 2;
        canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(screenScale, screenScale);
        canvas.clipRect(0, 0, WIDTH, HEIGHT);
        if (game.cabin) drawCabin(canvas);
        else drawPier(canvas);
        drawHotbar(canvas);
        control(canvas, BAG, 606, 29, "Mochila");
        if (inventory) drawInventory(canvas);
        else if (game.cabin) control(canvas, ACTION, 578, 285, "Sair");
        else {
            control(canvas, LEFT, 50, 294, "◀");
            control(canvas, RIGHT, 136, 294, "▶");
            control(canvas, UP, 93, 243, "▲");
            control(canvas, DOWN, 93, 333, "▼");
            control(canvas, JUMP, 578, 285, "Pular");
            control(canvas, ACTION, 512, 328, "Usar");
        }
        canvas.restore();
        if (running) postInvalidateOnAnimation();
    }

    private void drawPier(Canvas c) {
        float worldWidth = WIDTH / ZOOM;
        float cameraX = (float) PierGame.clamp(game.x - worldWidth / 2, 0, PierGame.WIDTH - worldWidth);
        float cameraY = (float) Math.max(-90, game.feet - 355);
        c.save();
        c.scale(ZOOM, ZOOM);
        c.translate(-cameraX, -cameraY);
        fill(c, 0, -120, PierGame.WIDTH, 565, sky.getPixel(0, 0));
        for (int x = 0; x < PierGame.WIDTH; x += 832)
            sprite(c, sky, 0, 0, 416, 160, x, -14, 832, 320);
        fill(c, PierGame.SHORE, PierGame.SEA_Y, PierGame.WIDTH, 565, 0xff216680);
        fill(c, PierGame.SHORE, 386, PierGame.WIDTH, 565, 0xff19546b);
        fill(c, PierGame.SHORE, 445, PierGame.WIDTH, 565, 0xff174659);
        c.save();
        c.clipPath(seabed);
        for (int x = 0; x < PierGame.WIDTH; x += 32) {
            int y = PierGame.floor(x) - 9;
            sprite(c, sand, 0, 0, 16, 32, x, y, 32, 64);
            for (int layer = y + 64; layer < 565; layer += 32)
                sprite(c, sand, 0, 16, 16, 16, x, layer, 32, 32);
        }
        c.restore();
        sprite(c, farol, 0, 0, farol.getWidth(), farol.getHeight(), 217,
                PierGame.BRIDGE_Y - farol.getHeight() * 2, farol.getWidth() * 2, farol.getHeight() * 2);
        sprite(c, dock, 0, 0, 112, 64, PierGame.SHORE, 252, 224, 128);
        float boatY = 120 + game.boatBob;
        sprite(c, boat, 0, 0, 208, 72, PierGame.BOAT_X, boatY, 416, 144);
        if (!game.swimming) drawHero(c);
        sprite(c, boat, 0, 72, 208, 40, PierGame.BOAT_X, boatY + 144, 416, 80);
        if (game.swimming) drawHero(c);
        if (game.swimming && game.depth > 0)
            fill(c, PierGame.SHORE, PierGame.SEA_Y, PierGame.WIDTH, 510, 0x30308098);
        drawWater(c, cameraX, worldWidth);
        c.restore();
    }

    private static Path makeSeabed() {
        Path path = new Path();
        path.moveTo(0, PierGame.BRIDGE_Y - 9);
        for (int x = PierGame.SHORE; x < PierGame.WIDTH; x += 2)
            path.lineTo(x, PierGame.floor(x) - 9);
        path.lineTo(PierGame.WIDTH, PierGame.floor(PierGame.WIDTH) - 9);
        path.lineTo(PierGame.WIDTH, 565);
        path.lineTo(0, 565);
        path.close();
        return path;
    }

    private void drawWater(Canvas c, float cameraX, float width) {
        int offset = (int) (step / 3 % 32);
        int first = Math.max(0, (int) cameraX / 32 * 32 - 32);
        for (int x = first; x < Math.min(PierGame.WIDTH, cameraX + width + 32); x += 32) {
            c.save();
            c.clipRect(x, PierGame.SEA_Y, x + 32, PierGame.SEA_Y + 32);
            sprite(c, water, 0, 0, 16, 16, x + offset, PierGame.SEA_Y, 32, 32);
            sprite(c, water, 0, 0, 16, 16, x + offset - 32, PierGame.SEA_Y, 32, 32);
            c.restore();
            sprite(c, waterDepth, 0, 0, 16, 1, x, PierGame.SEA_Y + 33, 32, 32);
        }
    }

    private void drawHero(Canvas c) {
        c.save();
        c.translate(Math.round(game.x), (float) game.feet);
        c.scale(game.facing, 1);
        if (game.swimming) {
            int frame = (int) (step / 18 % 4);
            sprite(c, sheet, (game.moving ? 768 : 640) + frame * 32, 96, 32, 48, -32, -96, 64, 96);
        } else if (!game.grounded) {
            int frame = game.fallSpeed < -1 ? 0 : game.fallSpeed > 1 ? 2 : 1;
            sprite(c, sheet, 16 + frame * 16, 64, 16, 32, -16, -64, 32, 64);
        } else {
            int x = game.moving ? 96 + (int) (step / 7 % 6) * 16 : (int) (step / 13 % 6) * 16;
            sprite(c, sheet, x, 0, 16, 32, -16, -64, 32, 64);
        }
        c.restore();
    }

    private void drawCabin(Canvas c) {
        fill(c, 0, 0, WIDTH, HEIGHT, 0xff2e201b);
        float scale = Math.min(590f / cabin.getWidth(), 300f / cabin.getHeight());
        float w = cabin.getWidth() * scale;
        float h = cabin.getHeight() * scale;
        sprite(c, cabin, 0, 0, cabin.getWidth(), cabin.getHeight(),
                (WIDTH - w) / 2, (HEIGHT - h) / 2, w, h);
    }

    private void drawHotbar(Canvas c) {
        sprite(c, bar, 0, 270, 322, 34, 159, 8, 322, 34);
        for (int i = 0; i < hotbar.length; i++) icon(c, hotbar[i], 167 + i * 32, 16);
        border(c, 159 + selected * 32, 8, 191 + selected * 32, 42, 0xffffd188);
    }

    private void drawInventory(Canvas c) {
        fill(c, 127, 91, 513, 226, 0xff432d21);
        border(c, 127, 91, 513, 226, 0xffb68a54);
        text(c, "Mochila", 320, 116, 20);
        for (int i = 0; i < backpack.length; i++) {
            int x = 156 + i * 33;
            fill(c, x, 133, x + 31, 166, 0xff281c18);
            icon(c, backpack[i], x + 8, 141);
        }
        int item = hotbar[selected];
        text(c, item == NONE ? "Espaço vazio" : ITEMS[item], 320, 186, 14);
        text(c, "Selecione um espaço na barra e toque na mochila.", 320, 207, 12);
    }

    private void icon(Canvas c, int id, int x, int y) {
        if (id == NONE) return;
        sprite(c, items, ICONS[id][0], ICONS[id][1], 16, 16, x, y, 16, 16);
    }

    private void control(Canvas c, int id, int x, int y, String label) {
        float radius = id == BAG ? 25 : 24;
        paint.setColor(pressed(id) ? 0xeeac804f : 0xd64a3226);
        c.drawCircle(x, y, radius, paint);
        paint.setColor(0xffecd1a3);
        paint.setStrokeWidth(1.5f);
        paint.setStyle(Paint.Style.STROKE);
        c.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        text(c, label, x, y + (id <= UP ? 6 : 4), id <= UP ? 19 : 11);
    }

    private void fill(Canvas c, float left, float top, float right, float bottom, int color) {
        paint.setColor(color);
        c.drawRect(left, top, right, bottom, paint);
    }

    private void border(Canvas c, float left, float top, float right, float bottom, int color) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        fill(c, left, top, right, bottom, color);
        paint.setStyle(Paint.Style.FILL);
    }

    private void text(Canvas c, String value, int x, int y, int size) {
        paint.setColor(0xffffecc9);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setAntiAlias(true);
        c.drawText(value, x, y, paint);
        paint.setAntiAlias(false);
    }

    private void sprite(Canvas c, Bitmap image, int sx, int sy, int sw, int sh,
            float x, float y, float w, float h) {
        source.set(sx, sy, sx + sw, sy + sh);
        target.set(x, y, x + w, y + h);
        paint.setAlpha(255);
        c.drawBitmap(image, source, target, paint);
    }

    private boolean pressed(int code) {
        if (keys[code]) return true;
        for (int i = 0; i < touch.size(); i++) if (touch.valueAt(i) == code) return true;
        return false;
    }

    private int hit(float x, float y) {
        if (near(x, y, 606, 29, 28)) return BAG;
        if (inventory) return 0;
        if (game.cabin) return near(x, y, 578, 285, 28) ? ACTION : 0;
        if (near(x, y, 50, 294, 30)) return LEFT;
        if (near(x, y, 136, 294, 30)) return RIGHT;
        if (near(x, y, 93, 243, 30)) return UP;
        if (near(x, y, 93, 333, 28)) return DOWN;
        if (near(x, y, 578, 285, 31)) return JUMP;
        return near(x, y, 512, 328, 26) ? ACTION : 0;
    }

    private static boolean near(float x, float y, int cx, int cy, int radius) {
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= radius * radius;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        int id = event.getPointerId(index);
        if (action == MotionEvent.ACTION_CANCEL) touch.clear();
        else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) touch.delete(id);
        else if (action == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < event.getPointerCount(); i++) {
                int key = event.getPointerId(i);
                int before = touch.get(key);
                if (before > 0 && before <= UP) {
                    int code = hit((event.getX(i) - offsetX) / screenScale, (event.getY(i) - offsetY) / screenScale);
                    touch.put(key, code <= UP ? code : before);
                }
            }
        } else if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            float x = (event.getX(index) - offsetX) / screenScale;
            float y = (event.getY(index) - offsetY) / screenScale;
            int code = hit(x, y);
            if (code == BAG) {
                inventory = !inventory;
                touch.clear();
                pendingJump = pendingAction = false;
            } else if (x >= 159 && x < 479 && y >= 8 && y < 42) {
                selected = (int) (x - 159) / 32;
            } else if (inventory && x >= 156 && x < 486 && y >= 133 && y < 166) {
                int slot = (int) (x - 156) / 33;
                int held = backpack[slot];
                backpack[slot] = hotbar[selected];
                hotbar[selected] = held;
            } else if (code != 0) {
                touch.put(id, code);
                if (code == JUMP) pendingJump = true;
                if (code == ACTION) pendingAction = true;
            }
        }
        return true;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        int code = gameKey(keyCode);
        if (code == 0) return super.onKeyDown(keyCode, event);
        if (!keys[code]) {
            if (code == JUMP) pendingJump = true;
            else if (code == ACTION) pendingAction = true;
            else if (code == BAG) inventory = !inventory;
        }
        keys[code] = true;
        return true;
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        int code = gameKey(keyCode);
        if (code == 0) return super.onKeyUp(keyCode, event);
        keys[code] = false;
        return true;
    }

    private static int gameKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_A: return LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_D: return RIGHT;
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W: return UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S: return DOWN;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_K: return JUMP;
            case KeyEvent.KEYCODE_BUTTON_X: case KeyEvent.KEYCODE_J: return ACTION;
            case KeyEvent.KEYCODE_BUTTON_Y: case KeyEvent.KEYCODE_I: return BAG;
            default: return 0;
        }
    }
}

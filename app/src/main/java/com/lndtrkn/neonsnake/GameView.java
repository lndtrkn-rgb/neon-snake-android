package com.lndtrkn.neonsnake;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * Neon Snake - a small arcade game rendered completely on a Canvas.
 * Swipe (or use the on-screen d-pad) to steer, eat the glowing orbs,
 * grow the snake and chase your high score.
 */
public class GameView extends View {

    private static final int COLS = 18;
    private static final int ROWS = 26;

    private static final int DIR_UP = 0;
    private static final int DIR_RIGHT = 1;
    private static final int DIR_DOWN = 2;
    private static final int DIR_LEFT = 3;

    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};

    private static final int STATE_READY = 0;
    private static final int STATE_PLAY = 1;
    private static final int STATE_OVER = 2;

    private static final int COL_BG_TOP = Color.parseColor("#0C1222");
    private static final int COL_BG_BOTTOM = Color.parseColor("#03050A");
    private static final int COL_GRID = Color.parseColor("#121C30");
    private static final int COL_HEAD = Color.parseColor("#A8FF60");
    private static final int COL_TAIL = Color.parseColor("#0E7A43");
    private static final int COL_FOOD = Color.parseColor("#FF2D55");
    private static final int COL_TEXT = Color.parseColor("#EAF2FF");
    private static final int COL_DIM = Color.parseColor("#8FA3C8");

    private final ArrayDeque<int[]> snake = new ArrayDeque<>();
    private final Random rnd = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF tmp = new RectF();
    private final SharedPreferences prefs;

    private final int[] food = new int[2];
    private int dir = DIR_RIGHT;
    private int nextDir = DIR_RIGHT;
    private int score = 0;
    private int best = 0;
    private int state = STATE_READY;
    private boolean paused = false;
    private long stepMs = 170;
    private long lastStep = 0;

    private final float density;
    private float cell = 0f;
    private float gridLeft, gridTop, gridW, gridH;
    private float fieldTop, fieldBottom, padCenterY, padRadius;
    private float downX, downY, swipeX, swipeY;
    private boolean swiped;

    public GameView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        prefs = context.getSharedPreferences("neon_snake", Context.MODE_PRIVATE);
        best = prefs.getInt("best", 0);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        reset();
        post(frame);
    }

    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            update();
            postInvalidateOnAnimation();
            postDelayed(this, 16);
        }
    };

    // ---------------------------------------------------------------- game

    private void reset() {
        snake.clear();
        int cx = COLS / 2;
        int cy = ROWS / 2;
        for (int i = 3; i >= 0; i--) {
            snake.addFirst(new int[]{cx - i, cy});
        }
        dir = DIR_RIGHT;
        nextDir = DIR_RIGHT;
        score = 0;
        paused = false;
        state = STATE_READY;
        stepMs = 170;
        lastStep = System.currentTimeMillis();
        placeFood();
    }

    private void update() {
        if (state != STATE_PLAY || paused) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastStep >= stepMs) {
            lastStep = now;
            step();
        }
    }

    private void step() {
        dir = nextDir;
        int[] head = snake.peekFirst();
        int nx = head[0] + DX[dir];
        int ny = head[1] + DY[dir];
        if (nx < 0 || nx >= COLS || ny < 0 || ny >= ROWS || occupied(nx, ny)) {
            state = STATE_OVER;
            return;
        }
        snake.addFirst(new int[]{nx, ny});
        if (nx == food[0] && ny == food[1]) {
            score++;
            if (score > best) {
                best = score;
                prefs.edit().putInt("best", best).apply();
            }
            placeFood();
            stepMs = Math.max(70, stepMs - 4);
        } else {
            snake.removeLast();
        }
    }

    private boolean occupied(int x, int y) {
        for (int[] s : snake) {
            if (s[0] == x && s[1] == y) {
                return true;
            }
        }
        return false;
    }

    private void placeFood() {
        for (int tries = 0; tries < 600; tries++) {
            food[0] = rnd.nextInt(COLS);
            food[1] = rnd.nextInt(ROWS);
            if (!occupied(food[0], food[1])) {
                return;
            }
        }
    }

    private void setDirection(int newDir) {
        if (newDir == dir || newDir == (dir + 2) % 4) {
            return;
        }
        nextDir = newDir;
        if (state == STATE_READY) {
            state = STATE_PLAY;
            lastStep = System.currentTimeMillis();
        }
    }

    public void setPaused(boolean value) {
        if (value && state == STATE_PLAY) {
            paused = true;
        } else if (!value) {
            paused = false;
            lastStep = System.currentTimeMillis();
        }
    }

    // -------------------------------------------------------------- layout

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fieldTop = h * 0.10f;
        fieldBottom = h * 0.76f;
        float cellW = w * 0.94f / COLS;
        float cellH = (fieldBottom - fieldTop) / ROWS;
        cell = Math.min(cellW, cellH);
        gridW = cell * COLS;
        gridH = cell * ROWS;
        gridLeft = (w - gridW) / 2f;
        gridTop = fieldTop + ((fieldBottom - fieldTop) - gridH) / 2f;
        padCenterY = h * 0.88f;
        padRadius = Math.min(h * 0.075f, cell * 1.7f);
    }

    // ---------------------------------------------------------------- draw

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, h, COL_BG_TOP, COL_BG_BOTTOM, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        drawField(canvas);
        drawFood(canvas);
        drawSnake(canvas);
        drawHud(canvas);
        drawPad(canvas);
        drawOverlay(canvas, w, h);
    }

    private void drawField(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(COL_GRID);
        for (int c = 0; c <= COLS; c++) {
            float x = gridLeft + c * cell;
            canvas.drawLine(x, gridTop, x, gridTop + gridH, paint);
        }
        for (int r = 0; r <= ROWS; r++) {
            float y = gridTop + r * cell;
            canvas.drawLine(gridLeft, y, gridLeft + gridW, y, paint);
        }
        paint.setColor(Color.parseColor("#1E2A44"));
        paint.setStrokeWidth(2f);
        tmp.set(gridLeft - 3, gridTop - 3, gridLeft + gridW + 3, gridTop + gridH + 3);
        canvas.drawRoundRect(tmp, 10f, 10f, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawFood(Canvas canvas) {
        float cx = gridLeft + (food[0] + 0.5f) * cell;
        float cy = gridTop + (food[1] + 0.5f) * cell;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 180.0);
        for (int i = 4; i >= 1; i--) {
            paint.setColor(Color.argb(18 * i, 255, 45, 85));
            canvas.drawCircle(cx, cy, cell * (0.22f + 0.16f * i) * (1f + 0.05f * pulse), paint);
        }
        paint.setColor(COL_FOOD);
        canvas.drawCircle(cx, cy, cell * 0.30f, paint);
        paint.setColor(Color.parseColor("#FFE1E8"));
        canvas.drawCircle(cx - cell * 0.09f, cy - cell * 0.09f, cell * 0.09f, paint);
    }

    private void drawSnake(Canvas canvas) {
        int[] head = snake.peekFirst();
        float hx = gridLeft + (head[0] + 0.5f) * cell;
        float hy = gridTop + (head[1] + 0.5f) * cell;
        paint.setColor(Color.argb(40, 57, 255, 20));
        canvas.drawCircle(hx, hy, cell * 0.85f, paint);

        int i = 0;
        int size = snake.size();
        for (int[] s : snake) {
            float t = size <= 1 ? 0f : i / (float) (size - 1);
            paint.setColor(lerp(COL_HEAD, COL_TAIL, t));
            float inset = cell * 0.07f;
            tmp.set(gridLeft + s[0] * cell + inset,
                    gridTop + s[1] * cell + inset,
                    gridLeft + (s[0] + 1) * cell - inset,
                    gridTop + (s[1] + 1) * cell - inset);
            canvas.drawRoundRect(tmp, cell * 0.30f, cell * 0.30f, paint);
            i++;
        }

        // eyes
        float ex = DX[dir] * cell * 0.14f;
        float ey = DY[dir] * cell * 0.14f;
        float px = -DY[dir] * cell * 0.16f;
        float py = DX[dir] * cell * 0.16f;
        paint.setColor(Color.parseColor("#08110A"));
        canvas.drawCircle(hx + ex + px, hy + ey + py, cell * 0.10f, paint);
        canvas.drawCircle(hx + ex - px, hy + ey - py, cell * 0.10f, paint);
    }

    private void drawHud(Canvas canvas) {
        int w = getWidth();
        paint.setColor(COL_TEXT);
        paint.setTextSize(20 * density);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("SCORE  " + score, 18 * density, 30 * density, paint);

        paint.setColor(COL_DIM);
        paint.setTextSize(16 * density);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("BEST  " + best, w - 58 * density, 30 * density, paint);

        // pause / play button
        float bx = w - 28 * density;
        float by = 28 * density;
        paint.setColor(Color.argb(45, 255, 255, 255));
        canvas.drawCircle(bx, by, 18 * density, paint);
        paint.setColor(COL_TEXT);
        if (paused) {
            path.reset();
            path.moveTo(bx - 5 * density, by - 8 * density);
            path.lineTo(bx + 8 * density, by);
            path.lineTo(bx - 5 * density, by + 8 * density);
            path.close();
            canvas.drawPath(path, paint);
        } else {
            canvas.drawRect(bx - 6 * density, by - 8 * density, bx - 1.5f * density, by + 8 * density, paint);
            canvas.drawRect(bx + 1.5f * density, by - 8 * density, bx + 6 * density, by + 8 * density, paint);
        }
    }

    private void drawPad(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = padCenterY;
        float r = padRadius;
        paint.setColor(Color.argb(26, 255, 255, 255));
        canvas.drawCircle(cx, cy, r * 1.75f, paint);
        paint.setColor(Color.argb(90, 200, 220, 255));
        drawArrow(canvas, cx, cy - r, 0);
        drawArrow(canvas, cx + r, cy, 90);
        drawArrow(canvas, cx, cy + r, 180);
        drawArrow(canvas, cx - r, cy, 270);
    }

    private void drawArrow(Canvas canvas, float cx, float cy, float deg) {
        float size = r();
        int save = canvas.save();
        canvas.rotate(deg, cx, cy);
        path.reset();
        path.moveTo(cx, cy - size);
        path.lineTo(cx + size * 0.8f, cy + size * 0.6f);
        path.lineTo(cx - size * 0.8f, cy + size * 0.6f);
        path.close();
        canvas.drawPath(path, paint);
        canvas.restoreToCount(save);
    }

    private float r() {
        return padRadius * 0.34f;
    }

    private void drawOverlay(Canvas canvas, int w, int h) {
        if (state == STATE_PLAY && !paused) {
            return;
        }
        paint.setColor(Color.argb(150, 3, 5, 10));
        canvas.drawRect(gridLeft - 3, gridTop - 3, gridLeft + gridW + 3, gridTop + gridH + 3, paint);
        paint.setTextAlign(Paint.Align.CENTER);
        float cx = w / 2f;
        float cy = gridTop + gridH / 2f;

        if (state == STATE_READY) {
            paint.setColor(COL_TEXT);
            paint.setTextSize(34 * density);
            paint.setLetterSpacing(0.18f);
            canvas.drawText("NEON SNAKE", cx, cy - 6 * density, paint);
            paint.setLetterSpacing(0.02f);
            paint.setColor(COL_DIM);
            paint.setTextSize(16 * density);
            canvas.drawText("swipe or tap to play", cx, cy + 26 * density, paint);
        } else if (state == STATE_OVER) {
            paint.setColor(COL_FOOD);
            paint.setTextSize(32 * density);
            paint.setLetterSpacing(0.12f);
            canvas.drawText("GAME OVER", cx, cy - 14 * density, paint);
            paint.setLetterSpacing(0.02f);
            paint.setColor(COL_TEXT);
            paint.setTextSize(20 * density);
            canvas.drawText("score " + score + "   best " + best, cx, cy + 18 * density, paint);
            paint.setColor(COL_DIM);
            paint.setTextSize(16 * density);
            canvas.drawText("tap to play again", cx, cy + 46 * density, paint);
        } else if (paused) {
            paint.setColor(COL_TEXT);
            paint.setTextSize(28 * density);
            paint.setLetterSpacing(0.14f);
            canvas.drawText("PAUSED", cx, cy, paint);
            paint.setLetterSpacing(0.02f);
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = swipeX = event.getX();
                downY = swipeY = event.getY();
                swiped = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getX() - swipeX;
                float dy = event.getY() - swipeY;
                if (!swiped && Math.hypot(dx, dy) > cell * 0.55f) {
                    if (Math.abs(dx) > Math.abs(dy)) {
                        setDirection(dx > 0 ? DIR_RIGHT : DIR_LEFT);
                    } else {
                        setDirection(dy > 0 ? DIR_DOWN : DIR_UP);
                    }
                    swipeX = event.getX();
                    swipeY = event.getY();
                    swiped = true;
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                float x = event.getX();
                float y = event.getY();
                if (swiped) {
                    return true;
                }
                // pause button
                float bx = getWidth() - 28 * density;
                float by = 28 * density;
                if (Math.hypot(x - bx, y - by) <= 26 * density) {
                    if (state == STATE_PLAY) {
                        paused = !paused;
                        lastStep = System.currentTimeMillis();
                    }
                    return true;
                }
                // d-pad
                if (y > fieldBottom + 4) {
                    float pcx = getWidth() / 2f;
                    float pcy = padCenterY;
                    if (Math.hypot(x - pcx, y - pcy) <= padRadius * 1.9f) {
                        float ddx = x - pcx;
                        float ddy = y - pcy;
                        if (Math.abs(ddx) > Math.abs(ddy)) {
                            setDirection(ddx > 0 ? DIR_RIGHT : DIR_LEFT);
                        } else {
                            setDirection(ddy > 0 ? DIR_DOWN : DIR_UP);
                        }
                    }
                    return true;
                }
                if (state == STATE_OVER) {
                    reset();
                } else if (state == STATE_READY) {
                    state = STATE_PLAY;
                    lastStep = System.currentTimeMillis();
                } else if (paused) {
                    paused = false;
                    lastStep = System.currentTimeMillis();
                }
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    private static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return Color.rgb((int) (ar + (br - ar) * t),
                (int) (ag + (bg - ag) * t),
                (int) (ab + (bb - ab) * t));
    }
}

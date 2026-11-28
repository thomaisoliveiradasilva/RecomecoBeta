package entidades;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import main.Game;

public class Entity {

	// VARIAVEIS
    protected double x;
    public double y;
    protected int width;
    protected int height;
    protected BufferedImage sprite;
    public double vy = 0;

    // CONTRUTOR
    public Entity(int x, int y, int width, int height, BufferedImage sprite){
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.sprite = sprite;

    }

    // METODO QUE ATUALIZA AS ENTIDADES
    public void tick(){

    }
    
    // RENDERIZA AS ENTIDADES 
    public void render(Graphics g) {
    	
    	if(sprite == null) {
    		return;
    	}
    	
    	int largura = (int) (sprite.getWidth() * Game.WORLD_SCALE);
    	int altura = (int) (sprite.getHeight() * Game.WORLD_SCALE);
    	
    	g.drawImage(sprite, largura, altura, null);

    }
    
    public int getLarguraVisual() {
        if (sprite == null) {
            return width;
        }

        return (int) (sprite.getWidth() * Game.WORLD_SCALE);
    }

    public void renderParaColeta(Graphics g) {
        render(g);
    }
    
    // METODOS DE ACESSO GET AND SET
    public void setX(int newX) {
    	this.x = newX;
    }
    
    public void setY(int newY) {
    	this.y = newY;
    }
    
    public int getX () {
        return (int)this.x;
    }

    // A CÂMERA USA A POSIÇÃO REAL; COLISÕES CONTINUAM USANDO getX().
    public double getXPreciso() {
        return x;
    }
    
    public double getYPreciso() {
    	return y;
    }
    
    public int getY() {
        return (int)this.y;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight(){
        return this.height;
    }
    
    public double getVy() {
    	return this.vy;   	
    }
    
    public Rectangle getHitbox() {
    	return new Rectangle(getX(), getY(), getWidth(),getHeight());
    }

}

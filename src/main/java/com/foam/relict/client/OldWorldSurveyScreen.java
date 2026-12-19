package com.foam.relict.client;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.OldWorldMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.neoforged.neoforge.network.PacketDistributor;

final class OldWorldSurveyScreen extends Screen {
    private static final int[] COLORS={0xff534a3c,0xff53757a,0xffb5a174,0xffc0c5bc,0xff566547,0xff444053,0xff7a7971,0xff859068};
    private OldWorldMap.View view;
    private OldWorldMap.Mark chosen;
    private EditBox name;
    private Button save, remove;
    private OldWorldSurveyScreen(OldWorldMap.View view){
        super(view.title().isEmpty()?Component.translatable("item.relict.old_world_map"):Component.literal(view.title()));this.view=view;
    }
    static void receive(OldWorldMap.View view){
        var mc=Minecraft.getInstance();
        if(view.opening())mc.setScreen(new OldWorldSurveyScreen(view));
        else if(mc.screen instanceof OldWorldSurveyScreen screen&&screen.view.id().equals(view.id())){
            screen.view=view;
            screen.select(null);
        }
    }
    private int scale(){return Math.max(1,Math.min(3,Math.min(width-20,height-98)/128));}
    private int side(){return 128*scale();}
    private int top(){return (height-side())/2-12;}
    private int left(){return (width-side())/2;}
    @Override protected void init(){
        int y=Math.min(height-22,top()+side()+25), field=Math.max(42,Math.min(120,width-110)),x=(width-field-94)/2;
        name=new EditBox(font,x,y,field,20,Component.translatable("survey.relict.rename"));
        name.setMaxLength(OldWorldMap.MAX_NAME);
        addRenderableWidget(name);
        save=addRenderableWidget(Button.builder(Component.translatable("survey.relict.rename"),b->edit(false)).bounds(x+field+3,y,44,20).build());
        remove=addRenderableWidget(Button.builder(Component.translatable("survey.relict.delete"),b->edit(true)).bounds(x+field+50,y,44,20).build());
        select(chosen);
    }
    private void select(OldWorldMap.Mark mark){
        chosen=mark;
        name.visible=save.visible=remove.visible=mark!=null;
        if(mark!=null){name.setValue(mark.name());setFocused(name);}
        else setFocused(null);
    }
    private void edit(boolean remove){
        if(chosen!=null)PacketDistributor.sendToServer(new OldWorldMap.Edit(view.id(),chosen.exactX(),chosen.exactZ(),remove,name.getValue()));
    }
    @Override public boolean mouseClicked(double mx,double my,int key){
        if(super.mouseClicked(mx,my,key))return true;
        if(key!=0)return false;
        var nearest=new java.util.ArrayList<OldWorldMap.Mark>();
        double best=49;
        for(var m:view.marks()){
            if(!m.kind().equals("album"))continue;
            double dx=left()+m.exactX()*scale()/32-mx,dz=top()+m.exactZ()*scale()/32-my,dist=dx*dx+dz*dz;
            if(dist<best){nearest.clear();best=dist;}
            if(dist==best)nearest.add(m);
        }
        select(nearest.isEmpty()?null:nearest.get((nearest.indexOf(chosen)+1)%nearest.size()));
        return !nearest.isEmpty();
    }
    private static String[] wonder(String kind){return switch(kind){
        case "gobekli_tepe" -> new String[]{"#######",".#.#.#.",".#.#.#.",".#.#.#.","......."};
        case "sun_gate","tiwanaku_sun_gate" -> new String[]{"..###..",".#####.","##...##","##...##","##...##"};
        case "stonehenge" -> new String[]{".......","###.###","#.#.#.#","#.#.#.#","......."};
        case "obelisk" -> new String[]{"...#...","..###..","..###..","..###..",".#####."};
        default -> null;
    };}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        renderBackground(g,mx,my,delta);
        int scale=scale(),size=side(),x=left(),z=top();
        g.fill(x-5,z-5,x+size+5,z+size+5,0xffbda681);
        for(int row=0;row<128;row++)for(int col=0;col<128;){
            int start=col,c=view.colors()[row*128+col++]&7;
            while(col<128&&(view.colors()[row*128+col]&7)==c)col++;
            g.fill(x+start*scale,z+row*scale,x+col*scale,z+(row+1)*scale,COLORS[c]);
        }
        g.drawCenteredString(font,title,width/2,z-18,0xfff0d9b3);
        g.drawCenteredString(font,Component.translatable("message.relict.survey.bounds",view.x(),view.z()),width/2,z+size+10,0xfff0d9b3);
        OldWorldMap.Mark hover=null;
        for(var mark:view.marks()){
            int a=x+mark.exactX()*scale/32,b=z+mark.exactZ()*scale/32;
            var kind=mark.kind();
            int color=kind.equals("album")?0xffa990c7:kind.equals("old_village")?0xffccb56d:kind.startsWith("human_")?0xffb9724e:0xffdfcba7;
            g.fill(a-2,b-2,a+3,b+3,0xff30251f);
            var glyph=wonder(kind);
            if(glyph!=null){
                g.fill(a-4,b-3,a+5,b+4,0xff30251f);
                for(int r=0;r<glyph.length;r++)for(int c=0;c<7;c++)if(glyph[r].charAt(c)=='#')
                    g.fill(a-3+c,b-2+r,a-2+c,b-1+r,color);
            }else if(kind.equals("shadow_lodge")){
                g.fill(a-2,b-2,a+3,b+1,0xff806652);g.fill(a-2,b,a-1,b+1,0xffddddcc);g.fill(a+1,b,a+2,b+1,0xffddddcc);
            }else{
                g.fill(a-1,b-2,a+2,b+1,color);
                if((kind.hashCode()&1)==0)g.fill(a-2,b-1,a+3,b,color);
                if((kind.hashCode()&2)==0)g.fill(a-2,b+1,a+3,b+2,color);
            }
            if(Math.abs(a-mx)<=4&&Math.abs(b-my)<=4)hover=mark;
        }
        var player=Minecraft.getInstance().player;
        if(player!=null&&player.level().dimension().equals(OldWorldKeys.OLD_WORLD)){
            int px=Math.floorDiv(player.getBlockX()-view.x(),32),pz=Math.floorDiv(player.getBlockZ()-view.z(),32);
            int qx=Math.clamp(px,0,127),qz=Math.clamp(pz,0,127),a=x+qx*scale,b=z+qz*scale;
            g.fill(a-1,b-1,a+2,b+2,0xffffffff);
            int dx=Integer.compare(px,qx),dz=Integer.compare(pz,qz);
            if(dx!=0||dz!=0)for(int d=2;d<=4;d++)g.fill(a+dx*d,b+dz*d,a+dx*d+1,b+dz*d+1,0xffffffff);
        }
        name.render(g,mx,my,delta);
        save.render(g,mx,my,delta);
        remove.render(g,mx,my,delta);
        if(hover!=null)g.renderTooltip(font,hover.name().isEmpty()?Component.translatableWithFallback("survey.relict."+hover.kind(),hover.kind()):Component.literal(hover.name()),mx,my);
    }
}

import cc.thonly.reverie_dreams.client.compat.ysm.NPCActionClock;
import dev.spm.core.api.BonePose;
import dev.spm.core.api.CancellationToken;
import dev.spm.core.api.Skeleton;
import dev.spm.core.api.ModelDocument.JsonArray;
import dev.spm.core.api.ModelDocument.JsonBoolean;
import dev.spm.core.api.ModelDocument.JsonNumber;
import dev.spm.core.api.ModelDocument.JsonObject;
import dev.spm.core.api.ModelDocument.JsonString;
import dev.spm.core.api.ModelDocument.JsonValue;
import dev.spm.core.scene.CodedAnimationCollection;
import dev.spm.core.scene.CodedControllerCommand;
import dev.spm.core.scene.CodedControllerDefinition;
import dev.spm.core.scene.CodedLoopMode;
import dev.spm.core.scene.CodedPlayDecision;
import dev.spm.core.scene.CodedPoseFrame;
import dev.spm.core.scene.MolangBindings;
import dev.spm.core.scene.MolangContext;
import dev.spm.core.scene.PoseAnimationLibrary;
import dev.spm.core.scene.SceneInputs;
import dev.spm.core.scene.ScriptBudget;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClockRegression {
    static int checks;
    static JsonObject obj(Object... pairs) {
        Map<String,JsonValue> map=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2)map.put((String)pairs[i], (JsonValue)pairs[i+1]);
        return new JsonObject(map);
    }
    static JsonArray vec(double x){return new JsonArray(List.of(new JsonNumber(x),new JsonNumber(0),new JsonNumber(0)));}
    static JsonValue string(String value){return new JsonString(value);}
    static ScriptBudget budget(){return new ScriptBudget(2_000_000,128,new CancellationToken());}
    static PoseAnimationLibrary library(String loop, boolean delay){ return library(loop,delay,false); }
    static PoseAnimationLibrary library(String loop, boolean delay, boolean expressionDelay){
        JsonObject clip=obj("loop",loop.equals("true")?new JsonBoolean(true):loop.equals("false")?new JsonBoolean(false):string(loop),"animation_length",new JsonNumber(10),
                "bones",obj("root",obj("position",obj("0",vec(0),"10",vec(10)))),
                "timeline",obj("1",string("v.past=1;"),"6",string("v.future=1;")));
        if(delay)clip=clip.with("start_delay",new JsonNumber(2)).with("loop_delay",expressionDelay?string("1"):new JsonNumber(1));
        return PoseAnimationLibrary.decode(obj("animations",obj("action",clip)),
                new Skeleton(List.of("root"),new int[]{-1},new float[3]),budget());
    }
    static CodedAnimationCollection collection(PoseAnimationLibrary lib){
        return new CodedAnimationCollection(lib,BonePose.identity(1),
                List.of(CodedControllerDefinition.hostDriven("player.main",0),CodedControllerDefinition.hostDriven("player.cap",0)),12,1);
    }
    static CodedPoseFrame frame(CodedAnimationCollection c,long frame,double elapsed,String channel, boolean reset){
        SceneInputs input=new SceneInputs(Map.of(),MolangBindings.empty(),true,SceneInputs.SyncMode.NONE,Map.of(),
                Map.of(channel,new CodedControllerCommand(CodedPlayDecision.CONTINUE,"action",CodedLoopMode.CLIP_DEFAULT,0,1,reset,false)));
        try(var scope=NPCActionClock.open("action",elapsed)){
            return c.evaluate(frame,frame*16_666_667L,input,budget());
        }
    }
    static double time(CodedPoseFrame f,String channel){return f.controllers().stream().filter(c->c.name().equals(channel)).findFirst().orElseThrow().animationTimeSeconds();}
    static void near(double actual,double expected,String why){checks++;if(Math.abs(actual-expected)>1e-5)throw new AssertionError(why+": "+actual+" != "+expected);}
    static void yes(boolean actual,String why){checks++;if(!actual)throw new AssertionError(why);}
    public static void main(String[] args){
        var lib=library("true",false);var c=collection(lib);
        var late=frame(c,0,5,"player.cap",true);
        near(time(late,"player.cap"),5,"late observer starts at server time");
        yes(!late.variables().containsKey("past"),"past timeline is not replayed");
        var expected=lib.sample("action",5,new MolangContext(Map.of(),Map.of(),Map.of(),budget()),BonePose.identity(1));
        near(late.pose().translations()[0],expected.translations()[0],"late observer bone pose");
        for(int i=1;i<=60;i++)late=frame(c,i,5+i/60.0,"player.cap",false);
        near(time(late,"player.cap"),6,"authoritative time progresses");
        yes(late.variables().getOrDefault("future",0d)==1,"future timeline still fires");
        near(time(frame(collection(lib),0,5,"player.cap",true),"player.cap"),5,"model reload resumes action");
        near(time(frame(collection(lib),0,8,"player.cap",true),"player.cap"),8,"independent second NPC clock");
        near(time(frame(collection(lib),0,5,"player.main",true),"player.main"),0,"movement channel untouched");
        near(time(frame(c,61,0,"player.cap",true),"player.cap"),0,"same action revision restart");
        near(time(frame(c,62,2,"player.cap",false),"player.cap"),2,"server clock forward discontinuity");
        near(time(frame(c,63,1,"player.cap",false),"player.cap"),1,"server clock rewind");
        near(time(frame(collection(lib),0,100005,"player.cap",true),"player.cap"),5,"long looping action without catch-up burst");
        var held=frame(collection(library("hold_on_last_frame",false)),0,25,"player.cap",true);
        near(time(held,"player.cap"),10,"hold last frame");
        var delayed=frame(collection(library("true",true)),0,7,"player.cap",true);
        near(time(delayed,"player.cap"),5,"start delay retained");
        near(time(frame(collection(library("true",true)),0,110007,"player.cap",true),"player.cap"),5,"long delayed loops seek arithmetically");
        var once=collection(library("false",false));
        near(time(frame(once,0,3,"player.cap",true),"player.cap"),3,"late one-shot resumes in progress");
        CodedPoseFrame ended=null;
        for(int i=1;i<=12;i++) ended=once.evaluate(i,i*16_666_667L,new SceneInputs(Map.of(),MolangBindings.empty(),true,SceneInputs.SyncMode.NONE,Map.of(),Map.of("player.cap",CodedControllerCommand.stop())),budget());
        yes(!ended.controllers().stream().filter(v->v.name().equals("player.cap")).findFirst().orElseThrow().contributing(),"expired one-shot stops after native fade");
        near(time(frame(collection(lib),0,0.375,"player.cap",true),"player.cap"),0.375,"fractional game tick phase");
        near(time(frame(collection(library("true",true)),0,1,"player.cap",true),"player.cap"),0,"start delay still waits");
        near(time(frame(collection(library("true",true,true)),0,110007,"player.cap",true),"player.cap"),5,"numeric string loop delay on late observation");
        yes("applied".equals(System.getProperty("rd.clock.hook")),"published core hook is exercised");
        try(var outer=NPCActionClock.open("action",4)){
            try(var inner=NPCActionClock.open("other",9)){
                near(time(frameUnscoped(collection(lib),0),"player.cap"),0,"nested scope does not steal action");
            }
            near(time(frameUnscoped(collection(lib),0),"player.cap"),4,"nested scope restores outer");
        }
        near(time(frameUnscoped(collection(lib),0),"player.cap"),0,"scope closes without leaking to other entities");
        System.out.println("PASS "+checks+" actual-core clock/pose/effect/isolation assertions");
    }
    static CodedPoseFrame frameUnscoped(CodedAnimationCollection c,long frame){
        return c.evaluate(frame,frame*16_666_667L,new SceneInputs(Map.of(),MolangBindings.empty(),true,SceneInputs.SyncMode.NONE,Map.of(),
                Map.of("player.cap",CodedControllerCommand.play("action",CodedLoopMode.CLIP_DEFAULT,0))),budget());
    }
}

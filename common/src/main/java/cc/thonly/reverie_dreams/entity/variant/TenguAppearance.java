package cc.thonly.reverie_dreams.entity.variant;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import java.util.Locale;

public enum TenguAppearance {
    WOLF_RED(false,false,0), WOLF_BLUE(false,false,1), WOLF_MOSS(false,false,2), WOLF_PLUM(false,false,3),
    CROW_RED(true,false,0), CROW_BLUE(true,false,1), CROW_OCHRE(true,false,2), CROW_PLUM(true,false,3),
    WOLF_FEMALE_RED(false,true,0), WOLF_FEMALE_BLUE(false,true,1), WOLF_FEMALE_MOSS(false,true,2), WOLF_FEMALE_PLUM(false,true,3),
    CROW_FEMALE_RED(true,true,0), CROW_FEMALE_BLUE(true,true,1), CROW_FEMALE_OCHRE(true,true,2), CROW_FEMALE_PLUM(true,true,3),
    WOLF_FEMALE_GUARD(false,"guard"), WOLF_FEMALE_RESIDENT(false,"resident"),
    CROW_FEMALE_TAVERN(true,"tavern"), CROW_FEMALE_REPORTER(true,"reporter"),
    CROW_FEMALE_SHOPKEEPER(true,"shopkeeper"), CROW_FEMALE_RESIDENT(true,"resident");

    private final boolean crow;
    private final boolean female;
    private final int index;
    private final Identifier modelId;
    private final boolean residentOutfit;
    TenguAppearance(boolean crow,boolean female,int index) {
        this.crow=crow;this.female=female;this.index=index;
        this.residentOutfit=false;
        this.modelId=Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID,(crow?"crow_tengu_":"white_wolf_tengu_")+(female?"female_":"")+String.format(Locale.ROOT,"%02d",index+1));
    }
    TenguAppearance(boolean crow,String role) {
        this.crow=crow;this.female=true;this.index=0;this.residentOutfit=true;
        this.modelId=Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID,(crow?"crow_tengu_":"white_wolf_tengu_")+"female_"+role);
    }
    public boolean crow(){return this.crow;}
    public boolean female(){return this.female;}
    public int index(){return this.index;}
    public Identifier modelId(){return this.modelId;}
    public Identifier resourceId(){return this.modelId.withPrefix("entity/");}
    public Identifier textureId(){return this.modelId.withPrefix("textures/entity/").withSuffix(".png");}
    /** Clothing keeps the original skeleton and animation contract; do not duplicate clips. */
    public Identifier animationId(){return this.residentOutfit?of(this.crow,true,0).resourceId():this.resourceId();}
    public boolean residentOutfit(){return this.residentOutfit;}
    /** Call once with a uniform nextInt(4): three female outcomes and one male. */
    public static boolean femaleSpawnRoll(int roll){return Math.floorMod(roll,4)!=0;}
    /** Assigning/reconciling a profession never changes a saved sex or a male's base variant. */
    public static TenguAppearance resolve(boolean crow,boolean female,int index,String role){
        var outfit=female?resident(crow,role):null;
        return outfit!=null?outfit:of(crow,female,index);
    }
    public static @Nullable TenguAppearance resident(boolean crow,String role){
        return switch(role){
            case "guard" -> crow?null:WOLF_FEMALE_GUARD;
            case "tavern" -> crow?CROW_FEMALE_TAVERN:null;
            case "reporter" -> crow?CROW_FEMALE_REPORTER:null;
            case "shopkeeper" -> crow?CROW_FEMALE_SHOPKEEPER:null;
            case "resident" -> crow?CROW_FEMALE_RESIDENT:WOLF_FEMALE_RESIDENT;
            default -> null;
        };
    }
    public static TenguAppearance of(boolean crow,int index){return of(crow,false,index);}
    public static TenguAppearance of(boolean crow,boolean female,int index){return values()[(female?8:0)+(crow?4:0)+Math.floorMod(index,4)];}
    public static TenguAppearance of(boolean crow,Identifier id){
        for(var v:values())if(!v.residentOutfit&&v.crow==crow&&v.modelId.equals(id))return v;
        return of(crow,0);
    }
}

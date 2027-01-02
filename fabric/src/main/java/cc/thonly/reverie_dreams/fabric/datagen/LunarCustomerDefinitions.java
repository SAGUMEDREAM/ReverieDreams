package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.CustomerBudget;
import cc.thonly.reverie_dreams.data.CustomerEvaluation;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.CustomerEvaluationConsts;
import cc.thonly.reverie_dreams.registry.content.CustomerOrderConsts;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.RoleChatConsts;
import cc.thonly.reverie_dreams.registry.content.RoleDescriptionConsts;
import java.util.List;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

public final class LunarCustomerDefinitions {
    private LunarCustomerDefinitions() {}

    public static void reisen(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.REISEN,
                new CustomerBudget(200, 350),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.OCEAN_FLAVOR,
                        FoodProperties.SWEET,
                        FoodProperties.PETITE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.SOJU,
                        BeverageProperties.BEER,
                        BeverageProperties.BITTER
                ),
                List.of(
                        RoleChatConsts.ROLE_REISEN_CHAT_0,
                        RoleChatConsts.ROLE_REISEN_CHAT_1,
                        RoleChatConsts.ROLE_REISEN_CHAT_2,
                        RoleChatConsts.ROLE_REISEN_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_REISEN_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_REISEN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_REISEN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_REISEN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_REISEN_EVALUATION_SEENREPELL
                )
        );
    }

    public static void watatsuki_toyohime(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.WATATSUKI_TOYOHIME,
                new CustomerBudget(1200, 1500),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.COOL,
                        FoodProperties.CULTURAL_DEPTH,
                        FoodProperties.FRUITY
                ),
                List.of(
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.SALTY,
                        FoodProperties.POWER_SURGE
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.SAKE,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_WATATSUKI_TOYOHIME_CHAT_0,
                        RoleChatConsts.ROLE_WATATSUKI_TOYOHIME_CHAT_1,
                        RoleChatConsts.ROLE_WATATSUKI_TOYOHIME_CHAT_2,
                        RoleChatConsts.ROLE_WATATSUKI_TOYOHIME_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_WATATSUKI_TOYOHIME_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_WATATSUKI_TOYOHIME_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_WATATSUKI_TOYOHIME_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_WATATSUKI_TOYOHIME_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_WATATSUKI_TOYOHIME_EVALUATION_SEENREPELL
                )
        );
    }

    public static void erin(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.ERIN,
                new CustomerBudget(2000, 2400),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.LEGENDARY,
                        FoodProperties.CULTURAL_DEPTH,
                        FoodProperties.DREAMLIKE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.RAW
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.SAKE,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.SWEET,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_ERIN_CHAT_0,
                        RoleChatConsts.ROLE_ERIN_CHAT_1,
                        RoleChatConsts.ROLE_ERIN_CHAT_2,
                        RoleChatConsts.ROLE_ERIN_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_ERIN_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_ERIN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_ERIN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_ERIN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_ERIN_EVALUATION_SEENREPELL
                )
        );
    }

    public static void mokou(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.HUZIWARA_NO_MOKOU,
                new CustomerBudget(300, 600),
                List.of(
                        FoodProperties.FIERY,
                        FoodProperties.FRUITY,
                        FoodProperties.GRILLED,
                        FoodProperties.FLAMING,
                        FoodProperties.SPICY
                ),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        BeverageProperties.SOJU,
                        BeverageProperties.PUNGENT,
                        BeverageProperties.BITTER
                ),
                List.of(
                        RoleChatConsts.ROLE_HUZIWARA_NO_MOKOU_CHAT_0,
                        RoleChatConsts.ROLE_HUZIWARA_NO_MOKOU_CHAT_1,
                        RoleChatConsts.ROLE_HUZIWARA_NO_MOKOU_CHAT_2,
                        RoleChatConsts.ROLE_HUZIWARA_NO_MOKOU_CHAT_3,
                        RoleChatConsts.ROLE_HUZIWARA_NO_MOKOU_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_HUZIWARA_NO_MOKOU_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUZIWARA_NO_MOKOU_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUZIWARA_NO_MOKOU_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUZIWARA_NO_MOKOU_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUZIWARA_NO_MOKOU_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_HUZIWARA_NO_MOKOU_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_HUZIWARA_NO_MOKOU_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_HUZIWARA_NO_MOKOU_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_HUZIWARA_NO_MOKOU_EVALUATION_SEENREPELL
                )
        );
    }

    public static void kaguya(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.HOURAISAN_KAGUYA,
                new CustomerBudget(1000, 1500),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.CULTURAL_DEPTH
                ),
                List.of(
                        FoodProperties.SIGNATURE,
                        FoodProperties.BIZARRE,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        BeverageProperties.SAKE,
                        BeverageProperties.CLASSICAL,
                        BeverageProperties.MODERN
                ),
                List.of(
                        RoleChatConsts.ROLE_HOURAISAN_KAGUYA_CHAT_0,
                        RoleChatConsts.ROLE_HOURAISAN_KAGUYA_CHAT_1,
                        RoleChatConsts.ROLE_HOURAISAN_KAGUYA_CHAT_2,
                        RoleChatConsts.ROLE_HOURAISAN_KAGUYA_CHAT_3,
                        RoleChatConsts.ROLE_HOURAISAN_KAGUYA_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_HOURAISAN_KAGUYA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOURAISAN_KAGUYA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOURAISAN_KAGUYA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOURAISAN_KAGUYA_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_HOURAISAN_KAGUYA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_HOURAISAN_KAGUYA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_HOURAISAN_KAGUYA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_HOURAISAN_KAGUYA_EVALUATION_SEENREPELL
                )
        );
    }
}

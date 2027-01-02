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

public final class TempleCustomerDefinitions {
    private TempleCustomerDefinitions() {}

    public static void register(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.TATARA_KOGASA,
                new CustomerBudget(150, 300),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.FILLING,
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.FIERY,
                        FoodProperties.SOUP_AND_STEW,
                        FoodProperties.SPICY
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_TATARA_KOGASA_CHAT_0,
                        RoleChatConsts.ROLE_TATARA_KOGASA_CHAT_1,
                        RoleChatConsts.ROLE_TATARA_KOGASA_CHAT_2,
                        RoleChatConsts.ROLE_TATARA_KOGASA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_TATARA_KOGASA_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_TATARA_KOGASA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_TATARA_KOGASA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_TATARA_KOGASA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_TATARA_KOGASA_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.HOUJUU_NUE,
                new CustomerBudget(300, 500),
                List.of(
                        FoodProperties.UMAMI,
                        FoodProperties.RAW,
                        FoodProperties.SIGNATURE,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.BIZARRE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.SOUR
                ),
                List.of(
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.SOJU,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_HOUJUU_NUE_CHAT_0,
                        RoleChatConsts.ROLE_HOUJUU_NUE_CHAT_1,
                        RoleChatConsts.ROLE_HOUJUU_NUE_CHAT_2,
                        RoleChatConsts.ROLE_HOUJUU_NUE_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_6,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOUJUU_NUE_7
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_HOUJUU_NUE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_HOUJUU_NUE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_HOUJUU_NUE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_HOUJUU_NUE_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.MONONOBE_NO_FUTO,
                new CustomerBudget(600, 900),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.LIGHT,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.FLAMING
                ),
                List.of(
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.RAW
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.BUBBLE
                ),
                List.of(
                        RoleChatConsts.ROLE_MONONOBE_NO_FUTO_CHAT_0,
                        RoleChatConsts.ROLE_MONONOBE_NO_FUTO_CHAT_1,
                        RoleChatConsts.ROLE_MONONOBE_NO_FUTO_CHAT_2,
                        RoleChatConsts.ROLE_MONONOBE_NO_FUTO_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_MONONOBE_NO_FUTO_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_MONONOBE_NO_FUTO_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_MONONOBE_NO_FUTO_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_MONONOBE_NO_FUTO_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_MONONOBE_NO_FUTO_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.KAKU_SEIGA,
                new CustomerBudget(400, 900),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.SWEET,
                        FoodProperties.PETITE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.FILLING
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.SAKE,
                        BeverageProperties.MODERN
                ),
                List.of(
                        RoleChatConsts.ROLE_KAKU_SEIGA_CHAT_0,
                        RoleChatConsts.ROLE_KAKU_SEIGA_CHAT_1,
                        RoleChatConsts.ROLE_KAKU_SEIGA_CHAT_2,
                        RoleChatConsts.ROLE_KAKU_SEIGA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAKU_SEIGA_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KAKU_SEIGA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KAKU_SEIGA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KAKU_SEIGA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KAKU_SEIGA_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.SOGA_NO_TOZIKO,
                new CustomerBudget(500, 600),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.GREASY,
                        FoodProperties.FILLING,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SIGNATURE,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.GRILLED
                ),
                List.of(
                        FoodProperties.SWEET,
                        FoodProperties.COOL
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.SOJU,
                        BeverageProperties.BEER,
                        BeverageProperties.BITTER
                ),
                List.of(
                        RoleChatConsts.ROLE_SOGA_NO_TOZIKO_CHAT_0,
                        RoleChatConsts.ROLE_SOGA_NO_TOZIKO_CHAT_1,
                        RoleChatConsts.ROLE_SOGA_NO_TOZIKO_CHAT_2,
                        RoleChatConsts.ROLE_SOGA_NO_TOZIKO_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_SOGA_NO_TOZIKO_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_SOGA_NO_TOZIKO_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_SOGA_NO_TOZIKO_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_SOGA_NO_TOZIKO_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_SOGA_NO_TOZIKO_EVALUATION_SEENREPELL
                )
        );

    }
}

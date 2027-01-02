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

public final class YakumoCustomerDefinitions {
    private YakumoCustomerDefinitions() {}

    public static void yukari(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.YUKARI,
                new CustomerBudget(4000, 6000),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.COOL,
                        FoodProperties.BIZARRE,
                        FoodProperties.SOUP_AND_STEW
                ),
                List.of(
                        FoodProperties.FILLING,
                        FoodProperties.MUSHROOMS
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.SOJU,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_YUKARI_CHAT_0,
                        RoleChatConsts.ROLE_YUKARI_CHAT_1,
                        RoleChatConsts.ROLE_YUKARI_CHAT_2,
                        RoleChatConsts.ROLE_YUKARI_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_YUKARI_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_YUKARI_DESCRIPTION_0
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_YUKARI_EVALUATION_SEENREPELL
                )
        );
    }

    public static void ran(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.RAN,
                new CustomerBudget(600, 1200),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.GREASY,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.LIGHT,
                        FoodProperties.FIERY,
                        FoodProperties.PETITE
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.SAKE,
                        BeverageProperties.PUNGENT,
                        BeverageProperties.BUBBLE,
                        BeverageProperties.REFRESHING
                ),
                List.of(
                        RoleChatConsts.ROLE_RAN_CHAT_0,
                        RoleChatConsts.ROLE_RAN_CHAT_1,
                        RoleChatConsts.ROLE_RAN_CHAT_2,
                        RoleChatConsts.ROLE_RAN_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_RAN_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_RAN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_RAN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_RAN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_RAN_EVALUATION_SEENREPELL
                )
        );
    }

    public static void chen(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.CHEN,
                new CustomerBudget(400, 600),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.GREASY,
                        FoodProperties.SWEET,
                        FoodProperties.GRILLED
                ),
                List.of(
                        FoodProperties.FIERY,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.PUNGENT
                ),
                List.of(
                        RoleChatConsts.ROLE_CHEN_CHAT_0,
                        RoleChatConsts.ROLE_CHEN_CHAT_1,
                        RoleChatConsts.ROLE_CHEN_CHAT_2,
                        RoleChatConsts.ROLE_CHEN_CHAT_3,
                        RoleChatConsts.ROLE_CHEN_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_CHEN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_CHEN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_CHEN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_CHEN_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_CHEN_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_CHEN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_CHEN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_CHEN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_CHEN_EVALUATION_SEENREPELL
                )
        );
    }
}

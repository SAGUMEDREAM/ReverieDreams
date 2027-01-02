package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.CustomerBudget;
import cc.thonly.reverie_dreams.data.CustomerEvaluation;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.CustomerEvaluationConsts;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.RoleChatConsts;
import cc.thonly.reverie_dreams.registry.content.RoleDescriptionConsts;
import java.util.List;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

public final class NetherworldCustomerDefinitions {
    private NetherworldCustomerDefinitions() {}

    public static void youmu(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.YOUMU,
                new CustomerBudget(300, 400),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.LIGHT,
                        FoodProperties.UMAMI,
                        FoodProperties.POWER_SURGE
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.SALTY,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.ALCOHOL_FREE,
                        BeverageProperties.CAN_HEATED
                ),
                List.of(
                        RoleChatConsts.ROLE_YOUMU_CHAT_0,
                        RoleChatConsts.ROLE_YOUMU_CHAT_1,
                        RoleChatConsts.ROLE_YOUMU_CHAT_2,
                        RoleChatConsts.ROLE_YOUMU_CHAT_3,
                        RoleChatConsts.ROLE_YOUMU_CHAT_4
                ),
                List.of(),
                List.of(
                        RoleDescriptionConsts.ROLE_YOUMU_DESCRIPTION_0
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_YOUMU_EVALUATION_SEENREPELL
                )
        );
    }

    public static void yuyuko(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.YUYUKO,
                new CustomerBudget(1500, 2000),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.FILLING,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        FoodProperties.LIGHT,
                        FoodProperties.PETITE
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.COCKTAIL
                ),
                List.of(
                        RoleChatConsts.ROLE_YUYUKO_CHAT_0,
                        RoleChatConsts.ROLE_YUYUKO_CHAT_1,
                        RoleChatConsts.ROLE_YUYUKO_CHAT_2,
                        RoleChatConsts.ROLE_YUYUKO_CHAT_3,
                        RoleChatConsts.ROLE_YUYUKO_CHAT_4
                ),
                List.of(),
                List.of(
                        RoleDescriptionConsts.ROLE_YUYUKO_DESCRIPTION_0
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_YUYUKO_EVALUATION_SEENREPELL
                )
        );
    }
}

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

public final class RoadsideCustomerDefinitions {
    private RoadsideCustomerDefinitions() {}

    public static void wriggle(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.WRIGGLE_NIGHTBUG,
                new CustomerBudget(200, 400),
                List.of(
                        FoodProperties.SWEET,
                        FoodProperties.RAW,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.LIGHT,
                        FoodProperties.COOL
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE
                ),
                List.of(
                        RoleChatConsts.ROLE_WRIGGLE_NIGHTBUG_CHAT_0,
                        RoleChatConsts.ROLE_WRIGGLE_NIGHTBUG_CHAT_1,
                        RoleChatConsts.ROLE_WRIGGLE_NIGHTBUG_CHAT_2,
                        RoleChatConsts.ROLE_WRIGGLE_NIGHTBUG_CHAT_3,
                        RoleChatConsts.ROLE_WRIGGLE_NIGHTBUG_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_WRIGGLE_NIGHTBUG_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_WRIGGLE_NIGHTBUG_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_WRIGGLE_NIGHTBUG_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_WRIGGLE_NIGHTBUG_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_WRIGGLE_NIGHTBUG_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_WRIGGLE_NIGHTBUG_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_WRIGGLE_NIGHTBUG_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_WRIGGLE_NIGHTBUG_EVALUATION_SEENREPELL
                )
        );
    }

    public static void rumia(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.RUMIA,
                new CustomerBudget(150, 350),
                List.of(
                        FoodProperties.FILLING,
                        FoodProperties.RAW,
                        FoodProperties.SIGNATURE,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        BeverageProperties.BITTER,
                        BeverageProperties.BUBBLE
                ),
                List.of(
                        RoleChatConsts.ROLE_RUMIA_CHAT_0,
                        RoleChatConsts.ROLE_RUMIA_CHAT_1,
                        RoleChatConsts.ROLE_RUMIA_CHAT_2,
                        RoleChatConsts.ROLE_RUMIA_CHAT_3,
                        RoleChatConsts.ROLE_RUMIA_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_RUMIA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_RUMIA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_RUMIA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_RUMIA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_RUMIA_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_RUMIA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_RUMIA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_RUMIA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_RUMIA_EVALUATION_SEENREPELL
                )
        );
    }

    public static void keine(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KAMISHIRASAWA_KEINE,
                new CustomerBudget(400, 800),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.LIGHT,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.CULTURAL_DEPTH
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.SALTY,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        BeverageProperties.SOJU,
                        BeverageProperties.SAKE,
                        BeverageProperties.LIQUEUR
                ),
                List.of(
                        RoleChatConsts.ROLE_KAMISHIRASAWA_KEINE_CHAT_0,
                        RoleChatConsts.ROLE_KAMISHIRASAWA_KEINE_CHAT_1,
                        RoleChatConsts.ROLE_KAMISHIRASAWA_KEINE_CHAT_2,
                        RoleChatConsts.ROLE_KAMISHIRASAWA_KEINE_CHAT_3,
                        RoleChatConsts.ROLE_KAMISHIRASAWA_KEINE_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAMISHIRASAWA_KEINE_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KAMISHIRASAWA_KEINE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KAMISHIRASAWA_KEINE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KAMISHIRASAWA_KEINE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KAMISHIRASAWA_KEINE_EVALUATION_SEENREPELL
                )
        );
    }

    public static void cirno(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.CIRNO,
                new CustomerBudget(100, 200),
                List.of(
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.COOL,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.CULTURAL_DEPTH,
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.SWEET
                ),
                List.of(
                        RoleChatConsts.ROLE_CIRNO_CHAT_0,
                        RoleChatConsts.ROLE_CIRNO_CHAT_1,
                        RoleChatConsts.ROLE_CIRNO_CHAT_2,
                        RoleChatConsts.ROLE_CIRNO_CHAT_3,
                        RoleChatConsts.ROLE_CIRNO_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_CIRNO_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_CIRNO_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_CIRNO_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_CIRNO_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_CIRNO_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_CIRNO_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_CIRNO_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_CIRNO_EVALUATION_SEENREPELL
                )
        );
    }
}

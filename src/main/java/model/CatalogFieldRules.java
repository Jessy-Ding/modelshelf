package model;

import java.util.Set;

/**
 * Canonical controlled values used by the seeded catalog.
 */
public final class CatalogFieldRules {

    private static final Set<String> ALLOWED_MODALITIES = Set.of(
            "TEXT", "IMAGE", "AUDIO", "VIDEO", "MULTIMODAL", "TABULAR"
    );
    private static final Set<String> ALLOWED_LICENSES = Set.of(
            "MIT", "APACHE_2_0", "BSD", "CC_BY_4_0", "CC_BY_SA_4_0",
            "COMMUNITY", "RESEARCH_ONLY", "MIXED", "OPEN", "OPEN_RAIL", "UNKNOWN"
    );
    private static final Set<String> ALLOWED_TASK_TYPES = Set.of(
            "CODE_GENERATION",
            "COMMONSENSE_REASONING",
            "DEEP_LEARNING_FRAMEWORK",
            "IMAGE_CLASSIFICATION",
            "IMAGE_SEGMENTATION",
            "IMAGE_TEXT_PRETRAINING",
            "IMAGE_TEXT_RETRIEVAL",
            "KNOWLEDGE_AND_REASONING_EVALUATION",
            "LLM_SERVING",
            "MATHEMATICAL_REASONING",
            "MODEL_LIBRARY",
            "MULTI_TURN_CONVERSATION_EVALUATION",
            "NATURAL_LANGUAGE_UNDERSTANDING",
            "OBJECT_DETECTION",
            "PRETRAINING_CORPUS",
            "QUESTION_ANSWERING",
            "REASONING_EVALUATION",
            "SPEECH_RECOGNITION",
            "TEXT_CLASSIFICATION",
            "TEXT_GENERATION",
            "TEXT_TO_IMAGE_GENERATION"
    );

    /** Prevents instantiation of this static validation utility. */
    private CatalogFieldRules() {
    }

    /**
     * Returns whether the catalog modality value is supported.
     *
     * @param modality modality value to validate
     * @return {@code true} when the modality is allowed
     */
    public static boolean isAllowedModality(String modality) {
        return modality != null && ALLOWED_MODALITIES.contains(modality.trim().toUpperCase(java.util.Locale.ROOT));
    }

    /**
     * Returns whether the catalog license value is supported.
     *
     * @param license license value to validate
     * @return {@code true} when the license is allowed
     */
    public static boolean isAllowedLicense(String license) {
        return license != null && ALLOWED_LICENSES.contains(license.trim().toUpperCase(java.util.Locale.ROOT));
    }

    /**
     * Returns whether the catalog task type value is supported.
     *
     * @param taskType task type value to validate
     * @return {@code true} when the task type is allowed
     */
    public static boolean isAllowedTaskType(String taskType) {
        return taskType != null && ALLOWED_TASK_TYPES.contains(taskType.trim().toUpperCase(java.util.Locale.ROOT));
    }
}

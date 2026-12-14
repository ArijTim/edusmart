class InvalidLLMOutputError(Exception):
    """The model kept producing invalid content after every retry. Mapped to 422 invalid_llm_output."""

    def __init__(self, details: list[str]):
        super().__init__("invalid LLM output")
        self.details = details

import { createContext, useContext } from "react";

export const FeedbackContext = createContext(null);

/**
 * @returns {{
 *   notify: (message: string, kind?: "success" | "error") => void,
 *   confirm: (options: { title: string, message: string, confirmLabel: string, cancelLabel?: string, danger?: boolean }) => Promise<boolean>
 * }}
 */
export const useFeedback = () => useContext(FeedbackContext);

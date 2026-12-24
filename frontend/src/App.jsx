import FeedbackProvider from "./components/ui/FeedbackProvider";
import AppRouter from "./router/AppRouter";

function App() {
  return (
    <FeedbackProvider>
      <AppRouter />
    </FeedbackProvider>
  );
}

export default App;

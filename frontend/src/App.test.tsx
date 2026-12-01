// @vitest-environment jsdom

import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import App from "./App";

test("renders the login page", () => {
  window.history.replaceState({}, "", "/login");

  render(<App />);

  expect(screen.getByRole("button", { name: /sign in/i })).toBeTruthy();
});

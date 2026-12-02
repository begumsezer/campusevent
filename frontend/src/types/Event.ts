
export interface Event {
  id: number;
  title: string;
  description: string;
  category: string;
  location: string;
  startDate: string;
  endDate: string;
  registrationDeadline: string;
  capacity: number;
  registeredCount: number;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
}
